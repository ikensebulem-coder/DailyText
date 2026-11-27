package ru.dailytext.widget
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.util.Calendar
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private var dayOffset = 0
    private val executor = Executors.newSingleThreadExecutor()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<Button>(R.id.btnPrev).setOnClickListener { dayOffset--; renderDay() }
        findViewById<Button>(R.id.btnToday).setOnClickListener { dayOffset = 0; renderDay() }
        findViewById<Button>(R.id.btnNext).setOnClickListener { dayOffset++; renderDay() }
        DailyWidgetProvider.scheduleMidnightAlarm(this)
        val m = AppWidgetManager.getInstance(this)
        val ids = m.getAppWidgetIds(ComponentName(this, DailyWidgetProvider::class.java))
        if (ids.isNotEmpty()) DailyWidgetProvider.updateAllWidgets(this, m, ids)
        renderDay()
    }
    private fun renderDay() {
        val dv = findViewById<TextView>(R.id.fullDate); val vv = findViewById<TextView>(R.id.fullVerse); val bv = findViewById<TextView>(R.id.fullBody)
        dv.text = "Загрузка..."; vv.text = ""; bv.text = ""
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
        executor.execute {
            val e = PdfTextRepository.getEntryForCalendar(this, cal)
            runOnUiThread { dv.text = e.dateTitle; vv.text = e.verse; bv.text = e.body }
        }
    }
}
