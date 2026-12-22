package app.parkguard

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.materialswitch.MaterialSwitch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Records the words on Pango's screens, so the detection can be tuned. */
class LearnActivity : AppCompatActivity() {
    private lateinit var content: LinearLayout
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        content = buildPage("מצב למידה", "לכוונון הזיהוי של פנגו", null)
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        content.removeAllViews()
        val top = content.card(Ui.MINT_D, 0)
        val sw = MaterialSwitch(this).apply {
            isChecked = prefs.learnMode
            setOnCheckedChangeListener { _, v -> prefs.learnMode = v }
        }
        top.row(null, "מקליט את המסכים של פנגו", null, sw, titleColor = Ui.MINT)
        top.text("הפעל, פתח את פנגו, הפעל ועצור חניה כרגיל, וחזור לכאן. אני שומר את המילים שמופיעות במסך, ורק של פנגו.", 14f)
        if (!PangoAccessibilityService.isEnabled(this)) {
            top.text("קריאת המסך עדיין כבויה, אז שום דבר לא ייקלט. אפשר להפעיל אותה בהגדרה הראשונה.", 14f, bold = true, color = Ui.AMBER, topDp = 8)
        }

        content.button("שלח לי את ההקלטה", BtnKind.PRIMARY) { share() }

        val caps = prefs.captures()
        content.section("מה נקלט" + if (caps.length() > 0) " (${caps.length()})" else "")
        if (caps.length() == 0) {
            content.text("עוד לא נקלט כלום.", 15f, color = Ui.SUB)
        }
        val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        for (i in 0 until minOf(caps.length(), 15)) {
            val o = caps.getJSONObject(i)
            val c = content.card(padDp = 14)
            val (label, bg, fg) = when (o.optString("r")) {
                "active" -> Triple("זוהה: חניה פעילה", Ui.MINT_D, Ui.MINT)
                "stopped" -> Triple("זוהה: אין חניה", Ui.AMBER_D, Ui.AMBER)
                else -> Triple("לא זוהה כלום", Ui.SURF2, Ui.SUB)
            }
            c.row(null, "מסך פנגו · ${fmt.format(Date(o.getLong("t")))}", null, pill(label, bg, fg, 13f))
            c.text("לחץ על מילה כדי להוסיף אותה לזיהוי:", 13f, color = Ui.MUTED)
            c.space(6)
            val flow = FlowLayout(this)
            val texts = o.getJSONArray("texts")
            for (j in 0 until texts.length()) {
                val w = texts.getString(j)
                flow.addView(pill(w).apply { setOnClickListener { addWordDialog(w) } })
            }
            c.addView(flow)
        }

        content.section("מילים לזיהוי")
        val k = content.card()
        k.text("חניה פעילה, אם מופיעה אחת מאלה:", 15f, bold = true, color = Ui.MINT)
        val activeEdit = editor(prefs.activeWords)
        k.addView(activeEdit)
        k.space(12)
        k.text("אין חניה (מסך ההתחלה או סיום), אם מופיעה אחת מאלה:", 15f, bold = true, color = Ui.AMBER)
        val stopEdit = editor(prefs.stopWords)
        k.addView(stopEdit)
        k.text("מילה אחת או ביטוי בכל שורה. \"חניה\" ו\"חנייה\" נחשבות אותו דבר, וגם פסיקים ושורות חדשות לא משנים.", 13f, color = Ui.MUTED, topDp = 6)
        k.space(8)
        k.addView(smallButton("שמור מילים") {
            prefs.activeWords = activeEdit.text.toString().lines()
            prefs.stopWords = stopEdit.text.toString().lines()
            Toast.makeText(this, "נשמר", Toast.LENGTH_SHORT).show()
            render()
        })

        content.space(10)
        content.button("החזר מילים לברירת מחדל", BtnKind.OUTLINE) {
            prefs.sp.edit().remove("activeWords").remove("stopWords").apply()
            render()
        }
        content.button("מחק את ההקלטות", BtnKind.OUTLINE) {
            prefs.clearCaptures()
            render()
        }
    }

    private fun editor(words: List<String>): EditText = EditText(this).apply {
        setText(words.joinToString("\n"))
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        minLines = 3
        gravity = Gravity.TOP or Gravity.START
        textDirection = android.view.View.TEXT_DIRECTION_RTL
        textSize = 16f
        setTextColor(Ui.INK)
        backgroundTintList = android.content.res.ColorStateList.valueOf(Ui.LINE)
    }

    private fun addWordDialog(word: String) {
        AlertDialog.Builder(this)
            .setTitle("\"$word\"")
            .setItems(arrayOf("להוסיף למילים של חניה פעילה", "להוסיף למילים של אין חניה")) { _, which ->
                if (which == 0) prefs.activeWords = (prefs.activeWords + word).distinct()
                else prefs.stopWords = (prefs.stopWords + word).distinct()
                Toast.makeText(this, "נוסף", Toast.LENGTH_SHORT).show()
                render()
            }
            .setNegativeButton("ביטול", null)
            .show()
    }

    private fun share() {
        val caps = prefs.captures()
        val sb = StringBuilder("Park Guard: הקלטת מסכים של פנגו\n\n")
        val fmt = SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault())
        for (i in caps.length() - 1 downTo 0) {
            val o: JSONObject = caps.getJSONObject(i)
            sb.append("[").append(fmt.format(Date(o.getLong("t")))).append("] ").append(o.optString("r")).append('\n')
            val t = o.getJSONArray("texts")
            for (j in 0 until t.length()) sb.append("  • ").append(t.getString(j)).append('\n')
            sb.append('\n')
        }
        sb.append("מילים לחניה פעילה: ").append(prefs.activeWords.joinToString(" | ")).append('\n')
        sb.append("מילים לאין חניה: ").append(prefs.stopWords.joinToString(" | ")).append('\n')
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, sb.toString())
        startActivity(Intent.createChooser(send, "שליחת ההקלטה"))
    }
}
