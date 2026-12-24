package app.parkguard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@Composable
fun Page(title: String, onBack: (() -> Unit)?, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Pg.Bg).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(PagePadding).padding(bottom = 24.dp)
    ) {
        TopBar(title, onBack = onBack)
        content()
    }
}

// ------------------------------------------------------------------ setup

data class SetupStep(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val done: Boolean,
    val action: () -> Unit = {},
    /** For steps the phone can't report on (Xiaomi settings): the user marks them done. */
    val confirm: (() -> Unit)? = null,
    val hint: String? = null,
    val hintAction: Pair<String, () -> Unit>? = null,
)

@Composable
fun SetupScreen(steps: List<SetupStep>, onTest: () -> Unit, onDone: () -> Unit) {
    Page("הגדרה ראשונה", onBack = onDone) {
        val done = steps.count { it.done }
        Gap(8.dp)
        Text(if (done == steps.size) "הכל מוכן" else "עוד ${steps.size - done} צעדים", style = MaterialTheme.typography.headlineSmall, color = Pg.Ink)
        Text("פעם אחת, ואז הכל אוטומטי", style = MaterialTheme.typography.bodyMedium, color = Pg.Sub)
        Gap(14.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            steps.forEach {
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(if (it.done) Pg.Accent else Pg.Surface2))
            }
        }
        Gap(18.dp)
        steps.forEach { st ->
            Panel(bg = Pg.Surface, border = if (st.done) null else Pg.Amber.copy(alpha = 0.6f), padding = 14.dp) {
                ListRow(icon = st.icon, title = st.title, subtitle = st.subtitle, iconTint = if (st.done) Pg.Accent else Pg.Amber) {
                    if (st.done) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = Pg.Accent, modifier = Modifier.size(28.dp))
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            SmallAction("הפעל", Pg.Amber, st.action)
                            if (st.confirm != null) TextButton(onClick = st.confirm) {
                                Text("סימנתי", style = MaterialTheme.typography.labelMedium, color = Pg.Sub)
                            }
                        }
                    }
                }
                if (!st.done && st.hint != null) {
                    Text(st.hint, style = MaterialTheme.typography.bodySmall, color = Pg.Sub, modifier = Modifier.padding(top = 4.dp))
                    st.hintAction?.let { (label, act) ->
                        TextButton(onClick = act) { Text(label, style = MaterialTheme.typography.labelMedium, color = Pg.Accent) }
                    }
                }
            }
            Gap(10.dp)
        }
        Gap(8.dp)
        SecondaryButton("שלח לי התראת ניסיון", filled = true, onClick = onTest)
        Gap(10.dp)
        PrimaryButton("סיום", onClick = onDone)
    }
}

@Composable
fun SmallAction(label: String, color: Color = Pg.Accent, onClick: () -> Unit) {
    val p = Pg
    val shape = RoundedCornerShape(p.buttonRadius?.let { minOf(it, 12.dp) } ?: 20.dp)
    Button(
        onClick = onClick, shape = shape, modifier = Modifier.height(38.dp).hardShadow(p, shape),
        border = if (p.outline > 0.dp) androidx.compose.foundation.BorderStroke(2.dp, p.Ink) else null,
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Pg.OnAccent),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp)
    ) { Text(label, style = MaterialTheme.typography.labelMedium) }
}

// ------------------------------------------------------------------ settings

data class SettingsState(
    val sigBt: Boolean, val sigDrive: Boolean, val sigDistance: Boolean,
    val carName: String?, val distance: Int, val repeatMinutes: Int, val maxRepeats: Int,
    val version: String, val active: Boolean,
    val themeMode: String = "system",
    val endWarnMinutes: Int = 15,
)

class SettingsActions(
    val setBt: (Boolean) -> Unit = {}, val setDrive: (Boolean) -> Unit = {}, val setDistance: (Boolean) -> Unit = {},
    val chooseDistance: () -> Unit = {}, val chooseRepeat: () -> Unit = {}, val chooseMax: () -> Unit = {},
    val sound: () -> Unit = {}, val learn: () -> Unit = {}, val setup: () -> Unit = {},
    val testLeave: () -> Unit = {}, val back: () -> Unit = {},
    val setTheme: (String) -> Unit = {},
    val testEnd: () -> Unit = {},
    val chooseEndWarn: () -> Unit = {},
)

@Composable
fun SettingsScreen(s: SettingsState, a: SettingsActions) {
    Page("הגדרות", onBack = a.back) {
        Panel(bg = Pg.HighlightDim, padding = 16.dp) {
            ListRow(icon = Icons.Rounded.Science, title = "בדיקת התראת יציאה",
                subtitle = "קופצת בעוד 10 שניות. נעל את המסך כדי לראות גם את המסך המלא.", titleColor = Pg.Accent,
                onClick = a.testLeave) {
                SmallAction("שלח", Pg.Accent, a.testLeave)
            }
        }
        SectionTitle("מראה")
        Segmented(
            listOf("system" to "לפי הטלפון", "light" to "בהיר", "dark" to "כהה"),
            s.themeMode, a.setTheme
        )
        SectionTitle("מתי להתריע שיצאת")
        Panel(padding = 14.dp) {
            ListRow(title = "הטלפון התחבר לרכב", subtitle = "הסימן הכי חזק" + (s.carName?.let { " · $it" } ?: "")) { PgSwitch(s.sigBt, a.setBt) }
            Divider()
            ListRow(title = "זוהתה נסיעה", subtitle = "חיישן התנועה של גוגל") { PgSwitch(s.sigDrive, a.setDrive) }
            Divider()
            ListRow(title = "התרחקת מהחניה", subtitle = "יותר מ-${s.distance} מטר מהמקום שבו התחלת") { PgSwitch(s.sigDistance, a.setDistance) }
            Divider()
            ValueRow("מרחק להתראה", "${s.distance} מטר", a.chooseDistance)
        }
        SectionTitle("לפני שהחניה נגמרת")
        Panel(padding = 14.dp) {
            ValueRow("להתריע", if (s.endWarnMinutes == 0) "כבוי" else "${s.endWarnMinutes} דקות לפני", a.chooseEndWarn)
            Divider()
            NavRow(Icons.Rounded.Science, "בדיקת התראת סוף חניה", "קופצת בעוד כמה שניות", a.testEnd)
        }
        SectionTitle("ההתראה כשיצאת")
        Panel(padding = 14.dp) {
            ValueRow("לחזור על ההתראה כל", "${s.repeatMinutes} דקות", a.chooseRepeat)
            Divider()
            ValueRow("מספר התראות מקסימלי", "${s.maxRepeats}", a.chooseMax)
            Divider()
            NavRow(Icons.Rounded.NotificationsActive, "צליל ורטט", "בהגדרות ההתראות של הטלפון", a.sound)
        }
        SectionTitle("כלים")
        Panel(padding = 14.dp) {
            NavRow(Icons.Rounded.Lightbulb, "מצב למידה", "הקלטת המסכים של פנגו לכוונון הזיהוי", a.learn)
            Divider()
            NavRow(Icons.Rounded.Tune, "הגדרה ראשונה", "הרשאות והגדרות שיאומי", a.setup)
        }
        Footnote("גרסה ${s.version} · לא עוצר חניה לבד, רק מזכיר ופותח את פנגו")
    }
}

@Composable
fun Segmented(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    val p = Pg
    val outer = RoundedCornerShape(16.dp)
    val inner = RoundedCornerShape(12.dp)
    // Bold and ticket mark the choice with a solid fill; the others with a raised white chip.
    val solid = p.outline > 0.dp
    Row(
        Modifier.fillMaxWidth().hardShadow(p, outer).clip(outer).background(if (p.outline > 0.dp) p.Surface else p.Surface2)
            .inkOutline(p, outer).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (key, label) ->
            val on = key == selected
            Box(
                Modifier.weight(1f).height(42.dp).clip(inner)
                    .background(if (on) (if (solid) p.Accent else p.Surface) else Color.Transparent)
                    .clickable { onSelect(key) },
                contentAlignment = Alignment.Center
            ) {
                Text(label, style = MaterialTheme.typography.titleSmall,
                    color = if (on) (if (solid) p.OnAccent else p.Ink) else p.Sub)
            }
        }
    }
}

@Composable
private fun ValueRow(title: String, value: String, onClick: () -> Unit) {
    ListRow(title = title, onClick = onClick) {
        Text(value, style = MaterialTheme.typography.titleSmall, color = Pg.Accent)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Pg.Muted, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun NavRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    ListRow(icon = icon, title = title, subtitle = subtitle, onClick = onClick) {
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Pg.Muted, modifier = Modifier.size(22.dp))
    }
}

// ------------------------------------------------------------------ learn mode

data class Capture(val time: String, val result: String, val texts: List<String>)

class LearnActions(
    val setLearn: (Boolean) -> Unit = {}, val share: () -> Unit = {}, val wordTapped: (String) -> Unit = {},
    val save: (String, String) -> Unit = { _, _ -> }, val reset: () -> Unit = {}, val clear: () -> Unit = {}, val back: () -> Unit = {},
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearnScreen(learn: Boolean, a11yOn: Boolean, captures: List<Capture>, activeWords: String, stopWords: String, a: LearnActions) {
    Page("מצב למידה", onBack = a.back) {
        Panel(bg = Pg.HighlightDim, padding = 16.dp) {
            ListRow(title = "מקליט את המסכים של פנגו", titleColor = Pg.Accent) { PgSwitch(learn, a.setLearn) }
            Text("פתח את פנגו, הפעל ועצור חניה כרגיל, וחזור לכאן. נשמרות רק המילים שעל המסך של פנגו.",
                style = MaterialTheme.typography.bodyMedium, color = Pg.Ink)
            if (!a11yOn) Text("קריאת המסך כבויה, אז שום דבר לא ייקלט.", style = MaterialTheme.typography.titleSmall,
                color = Pg.Amber, modifier = Modifier.padding(top = 8.dp))
        }
        Gap(12.dp)
        PrimaryButton("שלח לי את ההקלטה", onClick = a.share)
        SectionTitle("מה נקלט" + if (captures.isNotEmpty()) " (${captures.size})" else "")
        if (captures.isEmpty()) Text("עוד לא נקלט כלום.", style = MaterialTheme.typography.bodyMedium, color = Pg.Sub)
        captures.take(15).forEach { c ->
            Panel(padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("מסך פנגו · ${c.time}", style = MaterialTheme.typography.titleSmall, color = Pg.Ink, modifier = Modifier.weight(1f))
                    when (c.result) {
                        "active" -> Chip("חניה פעילה")
                        "scheduled" -> Chip("חניה מתוזמנת")
                        "offer" -> Chip("הצעה לתזמון", Pg.AmberDim, Pg.Amber)
                        "stopped" -> Chip("אין חניה", Pg.AmberDim, Pg.Amber)
                        else -> Chip("לא זוהה", Pg.Surface2, Pg.Sub, dot = false)
                    }
                }
                Gap(10.dp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    c.texts.forEach { w ->
                        Text(w, style = MaterialTheme.typography.bodySmall, color = Pg.Ink,
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Pg.Surface2)
                                .clickable { a.wordTapped(w) }.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                }
            }
            Gap(10.dp)
        }
        SectionTitle("מילים לזיהוי")
        var act by remember(activeWords) { mutableStateOf(activeWords) }
        var stop by remember(stopWords) { mutableStateOf(stopWords) }
        Panel(padding = 16.dp) {
            Text("חניה פעילה, אם מופיעה אחת מאלה:", style = MaterialTheme.typography.titleSmall, color = Pg.Accent)
            WordsField(act) { act = it }
            Gap(12.dp)
            Text("אין חניה, אם מופיעה אחת מאלה:", style = MaterialTheme.typography.titleSmall, color = Pg.Amber)
            WordsField(stop) { stop = it }
            Text("מילה או ביטוי בכל שורה. \"חניה\" ו\"חנייה\", פסיקים ושורות חדשות לא משנים.",
                style = MaterialTheme.typography.bodySmall, color = Pg.Muted, modifier = Modifier.padding(top = 6.dp))
            Gap(10.dp)
            SmallAction("שמור מילים") { a.save(act, stop) }
        }
        Gap(12.dp)
        SecondaryButton("החזר מילים לברירת מחדל", onClick = a.reset)
        Gap(10.dp)
        SecondaryButton("מחק את ההקלטות", onClick = a.clear)
    }
}

@Composable
private fun WordsField(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, minLines = 3,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = Pg.Ink),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Pg.Accent, unfocusedBorderColor = Pg.Line, cursorColor = Pg.Accent)
    )
}
