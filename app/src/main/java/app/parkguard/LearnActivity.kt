package app.parkguard

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.mutableIntStateOf
import app.parkguard.ui.Capture
import app.parkguard.ui.LearnActions
import app.parkguard.ui.LearnScreen
import app.parkguard.ui.ParkGuardTheme
import app.parkguard.ui.paletteFor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Records the words on Pango's screens, so the detection can be tuned. */
class LearnActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs
    private val tick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        val a = LearnActions(
            setLearn = { prefs.learnMode = it; tick.intValue++ },
            share = { share() },
            wordTapped = { addWordDialog(it) },
            save = { act, stop ->
                prefs.activeWords = act.lines()
                prefs.stopWords = stop.lines()
                Toast.makeText(this, "נשמר", Toast.LENGTH_SHORT).show()
                tick.intValue++
            },
            reset = { prefs.sp.edit().remove("activeWords").remove("stopWords").apply(); tick.intValue++ },
            clear = { prefs.clearCaptures(); tick.intValue++ },
            back = { finish() },
        )
        setContent {
            tick.intValue
            ParkGuardTheme(paletteFor(prefs.themeMode)) {
                LearnScreen(
                    learn = prefs.learnMode,
                    a11yOn = PangoAccessibilityService.isEnabled(this),
                    captures = captures(),
                    activeWords = prefs.activeWords.joinToString("\n"),
                    stopWords = prefs.stopWords.joinToString("\n"),
                    a = a
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        tick.intValue++
    }

    private fun captures(): List<Capture> {
        val arr = prefs.captures()
        val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val t = o.getJSONArray("texts")
            Capture(fmt.format(Date(o.getLong("t"))), o.optString("r"), (0 until t.length()).map { t.getString(it) })
        }
    }

    private fun addWordDialog(word: String) {
        AlertDialog.Builder(this)
            .setTitle("\"$word\"")
            .setItems(arrayOf("להוסיף למילים של חניה פעילה", "להוסיף למילים של אין חניה")) { _, which ->
                if (which == 0) prefs.activeWords = (prefs.activeWords + word).distinct()
                else prefs.stopWords = (prefs.stopWords + word).distinct()
                Toast.makeText(this, "נוסף", Toast.LENGTH_SHORT).show()
                tick.intValue++
            }
            .setNegativeButton("ביטול", null)
            .show()
    }

    private fun share() {
        val caps = prefs.captures()
        val sb = StringBuilder("Park Guard: הקלטת מסכים של פנגו\n\n")
        val fmt = SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault())
        for (i in caps.length() - 1 downTo 0) {
            val o = caps.getJSONObject(i)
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
