package app.classflow

import android.app.*
import android.os.Bundle
import android.os.CountDownTimer
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*
import android.text.InputType
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("classflow", MODE_PRIVATE) }
    private val bg = Color.rgb(12, 12, 23)
    private val panel = Color.rgb(27, 27, 45)
    private val purple = Color.rgb(155, 91, 255)
    private val white = Color.WHITE
    private var page = "Главная"
    private var timer: CountDownTimer? = null
    private var secondsLeft = 0
    private lateinit var content: LinearLayout
    private lateinit var clock: TextView

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); showApp() }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Int = 20) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun text(value: String, size: Float = 15f, color: Int = white, bold: Boolean = false) =
        TextView(this).apply { text = value; textSize = size; setTextColor(color); if (bold) setTypeface(null, Typeface.BOLD); setPadding(dp(2), dp(3), dp(2), dp(3)) }
    private fun button(label: String, action: () -> Unit) = text(label, 14f, white, true).apply {
        gravity = Gravity.CENTER; setPadding(dp(14), dp(12), dp(14), dp(12)); background = rounded(purple, 16); setOnClickListener { action() }
    }
    private fun card(title: String, subtitle: String = ""): LinearLayout {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(13), dp(16), dp(13)); background = rounded(panel, 18) }
        box.addView(text(title, 16f, white, true))
        if (subtitle.isNotBlank()) box.addView(text(subtitle, 13f, Color.LTGRAY))
        box.layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
        return box
    }
    private fun showApp() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(18), dp(14), dp(18), dp(10)) }
        header.addView(text("ClassFlow", 23f, white, true), LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(text("✦", 24f, purple, true)); root.addView(header)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(4), dp(16), dp(8)) }
        root.addView(ScrollView(this).apply { addView(content) }, LinearLayout.LayoutParams(-1, 0, 1f))
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(dp(5), dp(8), dp(5), dp(8)); setBackgroundColor(Color.rgb(20,20,34)) }
        listOf("Главная", "Расписание", "Задания", "Инструменты", "Настройки").forEach { item ->
            val v = text(item, 10f, if (item == page) purple else Color.LTGRAY, item == page)
            v.gravity = Gravity.CENTER; v.setPadding(dp(4), dp(10), dp(4), dp(10)); v.layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            v.setOnClickListener { page = item; render() }; nav.addView(v)
        }
        root.addView(nav); setContentView(root); render()
    }
    private fun render() {
        content.removeAllViews()
        when (page) { "Главная" -> home(); "Расписание" -> schedule(); "Задания" -> tasks(); "Инструменты" -> tools(); else -> settings() }
    }
    private fun home() {
        val date = SimpleDateFormat("EEEE, d MMMM", Locale("ru")).format(Date())
        content.addView(text(date.replaceFirstChar { it.uppercase() }, 13f, Color.LTGRAY))
        val welcome = card("Добро пожаловать!", "Твой учебный день под контролем")
        clock = text(SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()), 34f, white, true)
        welcome.addView(clock); welcome.addView(text("Сегодня уроков: ${todayLessons().size}", 13f, Color.LTGRAY)); content.addView(welcome)
        content.addView(card("Расписание на сегодня", nextLesson()))
        val timerCard = card("Таймер урока", "Установи длительность занятия или перемены")
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val input = EditText(this).apply { hint = "Минуты"; setHintTextColor(Color.GRAY); setTextColor(white); inputType = InputType.TYPE_CLASS_NUMBER; setText("45"); background = rounded(Color.rgb(43,43,65), 12); setPadding(dp(12), dp(8), dp(12), dp(8)) }
        row.addView(input, LinearLayout.LayoutParams(0, dp(46), 1f))
        val start = button("Старт") { val mins = input.text.toString().toIntOrNull()?.coerceIn(1,180) ?: 45; startTimer(mins * 60) }
        row.addView(start, LinearLayout.LayoutParams(-2,-2).apply { marginStart = dp(8) })
        timerCard.addView(row); timerCard.addView(button("Остановить таймер") { timer?.cancel(); secondsLeft = 0; Toast.makeText(this, "Таймер остановлен", Toast.LENGTH_SHORT).show() })
        content.addView(timerCard)
        content.addView(card("Домашние задания", "Осталось: ${tasksArray().length()}"))
        content.addView(button("Открыть задания") { page = "Задания"; render() })
    }
    private fun startTimer(seconds: Int) {
        timer?.cancel(); secondsLeft = seconds
        timer = object : CountDownTimer(seconds * 1000L, 1000) {
            override fun onTick(ms: Long) { secondsLeft = (ms / 1000).toInt(); if (page == "Главная") clock.text = String.format("%02d:%02d", secondsLeft / 60, secondsLeft % 60) }
            override fun onFinish() { secondsLeft = 0; Toast.makeText(this@MainActivity, "Время вышло!", Toast.LENGTH_LONG).show() }
        }.start()
        Toast.makeText(this, "Таймер запущен", Toast.LENGTH_SHORT).show()
    }
    private fun lessons() = try { JSONArray(prefs.getString("lessons", "[]")) } catch (_: Exception) { JSONArray() }
    private fun tasksArray() = try { JSONArray(prefs.getString("tasks", "[]")) } catch (_: Exception) { JSONArray() }
    private fun saveLessons(a: JSONArray) { prefs.edit().putString("lessons", a.toString()).apply() }
    private fun saveTasks(a: JSONArray) { prefs.edit().putString("tasks", a.toString()).apply() }
    private fun todayLessons(): List<JSONObject> {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val index = if (day == Calendar.SUNDAY) 6 else day - Calendar.MONDAY
        val a = lessons(); return (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optInt("day") == index }.sortedBy { it.optString("time") }
    }
    private fun nextLesson() = todayLessons().let { if (it.isEmpty()) "На сегодня уроки не добавлены. Открой расписание, чтобы заполнить его." else it.joinToString("\n") { lesson -> "• ${lesson.optString("time")} — ${lesson.optString("name")}" } }
    private fun schedule() {
        content.addView(text("Расписание", 22f, white, true))
        val days = listOf("Понедельник","Вторник","Среда","Четверг","Пятница","Суббота","Воскресенье")
        days.forEachIndexed { day, name ->
            val a = lessons(); val list = (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optInt("day") == day }.sortedBy { it.optString("time") }
            content.addView(card(name, if (list.isEmpty()) "Пока нет уроков" else list.joinToString("\n") { "${it.optString("time")}  •  ${it.optString("name")}" }))
        }
        content.addView(button("＋ Добавить урок") { addLesson() })
    }
    private fun addLesson() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8),dp(4),dp(8),dp(4)) }
        val name = EditText(this).apply { hint = "Название предмета" }; val time = EditText(this).apply { hint = "Время, например 09:00" }
        val day = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("Понедельник","Вторник","Среда","Четверг","Пятница","Суббота","Воскресенье")) }
        box.addView(name); box.addView(time); box.addView(day)
        AlertDialog.Builder(this).setTitle("Новый урок").setView(box).setNegativeButton("Отмена", null).setPositiveButton("Сохранить") { _, _ ->
            if (name.text.isNotBlank() && time.text.isNotBlank()) { val a = lessons(); a.put(JSONObject().put("name",name.text.toString()).put("time",time.text.toString()).put("day",day.selectedItemPosition)); saveLessons(a); render() }
        }.show()
    }
    private fun tasks() {
        content.addView(text("Домашние задания", 22f, white, true)); val a = tasksArray()
        if (a.length() == 0) content.addView(card("Пока пусто", "Добавь домашнее задание кнопкой ниже."))
        for (i in 0 until a.length()) {
            val obj = a.getJSONObject(i)
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; background = rounded(panel,16); setPadding(dp(12),dp(8),dp(8),dp(8)) }
            row.addView(text(obj.optString("subject") + "\n" + obj.optString("detail"),14f), LinearLayout.LayoutParams(0,-2,1f))
            row.addView(button("✓") { val new = JSONArray(); for (j in 0 until a.length()) if (j != i) new.put(a.getJSONObject(j)); saveTasks(new); render() })
            content.addView(row, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = dp(8) })
        }
        content.addView(button("＋ Добавить задание") { addTask() })
    }
    private fun addTask() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val subject = EditText(this).apply { hint = "Предмет" }; val detail = EditText(this).apply { hint = "Что задали?" }
        box.addView(subject); box.addView(detail)
        AlertDialog.Builder(this).setTitle("Домашнее задание").setView(box).setNegativeButton("Отмена",null).setPositiveButton("Добавить") { _, _ ->
            if (subject.text.isNotBlank() || detail.text.isNotBlank()) { val a = tasksArray(); a.put(JSONObject().put("subject",subject.text.toString()).put("detail",detail.text.toString())); saveTasks(a); render() }
        }.show()
    }
    private fun tools() {
        content.addView(text("Учебные инструменты",22f,white,true))
        content.addView(card("ИИ-Чат • Решение примеров","Введи простое уравнение — получи пошаговое объяснение."))
        val equation = EditText(this).apply { hint = "Например: 2x + 5 = 13"; setTextColor(white); setHintTextColor(Color.GRAY); background = rounded(panel); setPadding(dp(12),dp(12),dp(12),dp(12)) }
        content.addView(equation); content.addView(button("Решить") { AlertDialog.Builder(this).setTitle("Разбор решения").setMessage(solveLinear(equation.text.toString())).setPositiveButton("Понятно",null).show() })
        content.addView(card("Справочник формул","Алгебра • Геометрия • Физика • Проценты"))
        val formulas = listOf("D = b² − 4ac" to "Дискриминант квадратного уравнения","x = (−b ± √D) / 2a" to "Корни квадратного уравнения","S = a · b" to "Площадь прямоугольника","S = πr²" to "Площадь круга","P = 2(a + b)" to "Периметр прямоугольника","v = s / t" to "Скорость","F = ma" to "Второй закон Ньютона","E = mc²" to "Энергия и масса","I = U / R" to "Закон Ома","a² + b² = c²" to "Теорема Пифагора")
        formulas.forEach { content.addView(card(it.first,it.second)) }
        content.addView(card("Мини-игры","2048 • Сапёр • Память • Реакция • Быстрый счёт • Крестики-нолики"))
        content.addView(button("Играть: быстрый счёт") { mathGame() })
    }
    private fun solveLinear(raw: String): String {
        val s = raw.replace(" ","").lowercase()
        val m = Regex("^([+-]?\\d*)x([+-]\\d+)?=([+-]?\\d+)$").matchEntire(s)
            ?: return "Поддерживается формат ax+b=c, например 2x+5=13.\nПопробуй записать пример именно так."
        val at = m.groupValues[1]; val a = when(at) { "", "+" -> 1.0; "-" -> -1.0; else -> at.toDoubleOrNull() } ?: return "Не удалось прочитать коэффициент."
        val b = m.groupValues[2].toDoubleOrNull() ?: 0.0; val c = m.groupValues[3].toDoubleOrNull() ?: return "Не удалось прочитать правую часть."
        if (a == 0.0) return "Коэффициент при x не должен быть равен нулю."
        val x = (c-b)/a
        return "1. Переносим свободное число: ax = c − b\n2. Подставляем: $a·x = $c − ($b)\n3. Делим обе части на $a.\n\nОтвет: x = ${String.format(Locale.US,"%.3f",x).trimEnd('0').trimEnd('.')}\n\nЛокальный учебный помощник поддерживает линейные уравнения вида ax+b=c."
    }
    private fun mathGame() {
        val x=(2..12).random(); val y=(2..12).random(); val answer=x*y
        val input=EditText(this).apply { hint="Ответ"; inputType=InputType.TYPE_CLASS_NUMBER }
        AlertDialog.Builder(this).setTitle("Быстрый счёт").setMessage("$x × $y = ?").setView(input)
            .setPositiveButton("Проверить") { _, _ -> Toast.makeText(this,if(input.text.toString().toIntOrNull()==answer) "Верно! Отличная работа." else "Правильный ответ: $answer",Toast.LENGTH_LONG).show() }
            .setNegativeButton("Закрыть",null).show()
    }
    private fun settings() {
        content.addView(text("Настройки",22f,white,true)); content.addView(card("Оформление","ClassFlow • Midnight"))
        content.addView(card("Данные","Расписание и задания хранятся локально на устройстве. Интернет не требуется."))
        content.addView(button("Очистить все данные") { AlertDialog.Builder(this).setTitle("Очистить данные?").setMessage("Будут удалены расписание и домашние задания.")
            .setNegativeButton("Отмена",null).setPositiveButton("Очистить") { _, _ -> prefs.edit().clear().apply(); render() }.show() })
        content.addView(card("О приложении","ClassFlow 1.0.0\nУчёба и перемены в одном приложении."))
    }
}
