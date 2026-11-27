package ru.dailytext.widget
import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.util.Calendar

data class DayEntry(val dateTitle: String, val verse: String, val body: String)

object PdfTextRepository {
    private val monthsGenitive = arrayOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря")
    private val daysOfWeek = arrayOf("Воскресенье", "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота")
    private val dateHeaderRegex = Regex("""^(Понедельник|Вторник|Среда|Четверг|Пятница|Суббота|Воскресенье),\s+\d{1,2}\s+(января|февраля|марта|апреля|мая|июня|июля|августа|сентября|октября|ноября|декабря)$""", RegexOption.IGNORE_CASE)
    private val cachedYears = mutableMapOf<Int, String>()

    fun getEntryForCalendar(context: Context, cal: Calendar): DayEntry {
        PDFBoxResourceLoader.init(context.applicationContext)
        val year = cal.get(Calendar.YEAR)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthName = monthsGenitive[cal.get(Calendar.MONTH)]
        val dowName = daysOfWeek[cal.get(Calendar.DAY_OF_WEEK) - 1]
        val expectedHeader = "$dowName, $day $monthName"
        val prefs = context.getSharedPreferences("daily_cache", Context.MODE_PRIVATE)
        val key = "${year}_${cal.get(Calendar.MONTH) + 1}_$day"
        val ct = prefs.getString("${key}_t", null)
        val cv = prefs.getString("${key}_v", null)
        val cb = prefs.getString("${key}_b", null)
        if (ct != null && cv != null && cb != null) return DayEntry(ct, cv, cb)

        val fullText = cachedYears[year] ?: try {
            context.assets.open("$year.pdf").use { input ->
                PDDocument.load(input).use { doc ->
                    PDFTextStripper().apply { sortByPosition = true; startPage = 9 }.getText(doc).also { cachedYears[year] = it }
                }
            }
        } catch (_: Exception) { "" }

        if (fullText.isBlank()) return DayEntry(expectedHeader, "Текст для $year года не найден.", "")
        val lines = fullText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val targetSuffix = ", $day $monthName".lowercase()
        val startIdx = lines.indexOfFirst { it.lowercase().endsWith(targetSuffix) && dateHeaderRegex.matches(it) }
        if (startIdx == -1) return DayEntry(expectedHeader, "Запись на $day $monthName не найдена.", "")

        val title = lines[startIdx]
        val contentLines = mutableListOf<String>()
        for (i in (startIdx + 1) until lines.size) {
            val line = lines[i]
            if (dateHeaderRegex.matches(line) || line.startsWith("Чтение Библии ") || line.startsWith("ДЕНЬ ВЕЧЕРИ")) break
            if (line.matches(Regex("""^\d{1,3}$"""))) continue
            contentLines.add(line)
        }
        val verseLines = mutableListOf<String>()
        var bodyStart = 0
        for (i in contentLines.indices) {
            verseLines.add(contentLines[i])
            bodyStart = i + 1
            if (contentLines[i].endsWith(").") || contentLines[i].endsWith(").»") || contentLines[i].endsWith(")") || verseLines.size >= 5) break
        }
        val verse = verseLines.joinToString(" ").replace("- ", "")
        val body = contentLines.drop(bodyStart).joinToString(" ").replace(Regex("""([а-яА-ЯёЁ])-\s+([а-яА-ЯёЁ])"""), "$1$2")
        prefs.edit().putString("${key}_t", title).putString("${key}_v", verse).putString("${key}_b", body).apply()
        return DayEntry(title, verse, body)
    }
}
