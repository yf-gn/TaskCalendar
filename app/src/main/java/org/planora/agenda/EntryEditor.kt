package org.planora.agenda

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class EntryEditor : Activity() {
    private lateinit var store: AgendaStore
    private lateinit var nameInput: EditText
    private lateinit var notesInput: EditText
    private lateinit var dateButton: Button
    private lateinit var timeButton: Button
    private var number = 0L
    private var day = LocalDate.now()
    private var time = LocalTime.now().plusMinutes(15).withSecond(0).withNano(0)
    private var original: AgendaEntry? = null
    private val displayDate = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT)
    private val displayTime = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = AgendaStore(this)
        number = intent.getLongExtra("entry_number", 0L)
        original = if (number == 0L) null else store.find(number)
        if (number != 0L && original == null) {
            Toast.makeText(this, "Задача не найдена", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        day = original?.day ?: intent.getStringExtra("selected_day")?.let { LocalDate.parse(it) } ?: LocalDate.now()
        time = original?.start ?: time
        savedInstanceState?.getString("day")?.let { day = LocalDate.parse(it) }
        savedInstanceState?.getString("time")?.let { time = LocalTime.parse(it) }
        makeForm(savedInstanceState)
    }

    private fun makeForm(savedState: Bundle?) {
        val root = page()
        root.fill(label("Planora", 18f, Palette.violet, true))
        root.addView(gap(20))
        root.fill(label(if (number == 0L) "Новая задача" else "Изменить задачу", 30f, Palette.navy, true))
        root.addView(gap(18))

        val form = column().apply {
            background = rounded(Palette.paper, 20, Palette.rule)
            setPadding(dp(18), dp(20), dp(18), dp(20))
        }
        form.fill(label("Название", 14f, Palette.navy, true))
        nameInput = field("Например, занятие", false).apply {
            setText(savedState?.getString("name") ?: original?.name.orEmpty())
        }
        form.addView(nameInput)
        form.addView(gap(18))
        form.fill(label("Описание", 14f, Palette.navy, true))
        notesInput = field("Дополнительная информация", true).apply {
            setText(savedState?.getString("notes") ?: original?.notes.orEmpty())
        }
        form.addView(notesInput)
        form.addView(gap(18))

        val labels = row()
        labels.weighted(label("Дата", 14f, Palette.navy, true))
        labels.weighted(label("Время", 14f, Palette.navy, true))
        form.fill(labels)
        form.addView(gap(8))
        val selectors = row()
        dateButton = action("", false).apply {
            setOnClickListener {
                DatePickerDialog(this@EntryEditor, { _, y, m, d ->
                    day = LocalDate.of(y, m + 1, d)
                    showSelection()
                }, day.year, day.monthValue - 1, day.dayOfMonth).show()
            }
        }
        timeButton = action("", false).apply {
            setOnClickListener {
                TimePickerDialog(this@EntryEditor, { _, hour, minute ->
                    time = LocalTime.of(hour, minute)
                    showSelection()
                }, time.hour, time.minute, true).show()
            }
        }
        selectors.weighted(dateButton)
        selectors.addView(timeButton, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(12) })
        form.fill(selectors)
        root.fill(form)
        showSelection()

        root.addView(gap(24))
        root.fill(action("Сохранить задачу").apply { setOnClickListener { saveEntry() } })
        root.addView(gap(10))
        root.fill(action("Отмена", false).apply { setOnClickListener { finish() } })
    }

    private fun field(hintText: String, multiline: Boolean) = EditText(this).apply {
        hint = hintText
        textSize = 16f
        setTextColor(Palette.ink)
        setHintTextColor(Palette.subtle)
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
            (if (multiline) InputType.TYPE_TEXT_FLAG_MULTI_LINE else 0)
        minLines = if (multiline) 3 else 1
        gravity = Gravity.TOP or Gravity.START
        background = rounded(Palette.canvas, 12, Palette.rule)
        setPadding(dp(12), dp(12), dp(12), dp(12))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }

    private fun showSelection() {
        dateButton.text = day.format(displayDate)
        timeButton.text = time.format(displayTime)
    }

    private fun saveEntry() {
        val name = nameInput.text.toString().trim()
        if (name.isEmpty()) {
            nameInput.error = "Введите название задачи"
            nameInput.requestFocus()
            return
        }
        val moved = original?.day != day || original?.start != time
        if (moved && !LocalDateTime.of(day, time).isAfter(LocalDateTime.now())) {
            Toast.makeText(this, "Выберите дату и время в будущем", Toast.LENGTH_SHORT).show()
            return
        }
        if (store.save(AgendaEntry(number, name, notesInput.text.toString().trim(), day, time))) {
            Toast.makeText(this, "Задача сохранена", Toast.LENGTH_SHORT).show()
            finish()
        } else {
            Toast.makeText(this, "Не удалось сохранить задачу", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (::nameInput.isInitialized) {
            outState.putString("name", nameInput.text.toString())
            outState.putString("notes", notesInput.text.toString())
            outState.putString("day", day.toString())
            outState.putString("time", time.toString())
        }
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        store.close()
        super.onDestroy()
    }
}
