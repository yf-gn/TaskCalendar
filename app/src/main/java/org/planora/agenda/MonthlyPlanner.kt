package org.planora.agenda

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class MonthlyPlanner : Activity() {
    private val russian = Locale.forLanguageTag("ru-RU")
    private val headingFormat = DateTimeFormatter.ofPattern("LLLL yyyy", russian)
    private val dayFormat = DateTimeFormatter.ofPattern("d MMMM", russian)
    private val clockFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    private lateinit var store: AgendaStore
    private lateinit var monthTitle: TextView
    private lateinit var calendarRows: LinearLayout
    private lateinit var dayTitle: TextView
    private lateinit var countLabel: TextView
    private lateinit var entryList: LinearLayout
    private var activeDay = LocalDate.now()
    private var visibleMonth = YearMonth.from(activeDay)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = AgendaStore(this)
        savedInstanceState?.getString("day")?.let { activeDay = LocalDate.parse(it) }
        savedInstanceState?.getString("month")?.let { visibleMonth = YearMonth.parse(it) }
        buildPage()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("day", activeDay.toString())
        outState.putString("month", visibleMonth.toString())
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        store.close()
        super.onDestroy()
    }

    private fun buildPage() {
        val root = page()
        val header = row()
        header.weighted(label("Planora", 19f, Palette.violet, true))
        header.addView(action("Сегодня", false).apply {
            setOnClickListener {
                activeDay = LocalDate.now()
                visibleMonth = YearMonth.from(activeDay)
                refresh()
            }
        })
        root.fill(header)
        root.addView(gap(20))
        root.fill(label("Расписание", 32f, Palette.navy, true))
        root.addView(gap(4))
        root.fill(label("Ваши задачи и важные даты", 15f, Palette.subtle))
        root.addView(gap(20))

        val panel = column().apply {
            background = rounded(Palette.paper, 20, Palette.rule)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        val controls = row()
        controls.addView(action("‹", false).apply {
            textSize = 23f
            contentDescription = "Предыдущий месяц"
            setOnClickListener { changeMonth(-1) }
        }, LinearLayout.LayoutParams(dp(46), dp(44)))
        monthTitle = label("", 17f, Palette.navy, true).apply { gravity = Gravity.CENTER }
        controls.weighted(monthTitle)
        controls.addView(action("›", false).apply {
            textSize = 23f
            contentDescription = "Следующий месяц"
            setOnClickListener { changeMonth(1) }
        }, LinearLayout.LayoutParams(dp(46), dp(44)))
        panel.fill(controls)
        panel.addView(gap(10))
        calendarRows = column()
        panel.fill(calendarRows)
        root.fill(panel)

        root.addView(gap(20))
        val dateHeading = row()
        dayTitle = label("", 23f, Palette.navy, true)
        dateHeading.weighted(dayTitle)
        countLabel = label("", 13f, Palette.subtle)
        dateHeading.addView(countLabel)
        root.fill(dateHeading)
        root.addView(gap(12))
        entryList = column()
        root.fill(entryList)
        root.addView(gap(12))
        root.fill(action("+  Новая задача").apply { setOnClickListener { openEditor() } })
    }

    private fun changeMonth(offset: Long) {
        visibleMonth = visibleMonth.plusMonths(offset)
        val current = LocalDate.now()
        activeDay = if (YearMonth.from(current) == visibleMonth) current else visibleMonth.atDay(1)
        refresh()
    }

    private fun refresh() {
        monthTitle.text = visibleMonth.format(headingFormat).replaceFirstChar { it.uppercase(russian) }
        drawCalendar()
        showEntries()
    }

    private fun drawCalendar() {
        calendarRows.removeAllViews()
        val daysHeader = row()
        for (dayName in listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС")) {
            daysHeader.addView(label(dayName, 11f, Palette.subtle, true).apply {
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(0, dp(28), 1f))
        }
        calendarRows.fill(daysHeader)

        val first = visibleMonth.atDay(1)
        val last = visibleMonth.atEndOfMonth()
        val occupied = store.occupiedDays(first, last)
        var weekStart = first.minusDays((first.dayOfWeek.value - 1).toLong())
        while (!weekStart.isAfter(last)) {
            val week = row()
            for (offset in 0..6) {
                val date = weekStart.plusDays(offset.toLong())
                week.addView(dateCell(date, occupied), LinearLayout.LayoutParams(0, dp(48), 1f))
            }
            calendarRows.fill(week)
            weekStart = weekStart.plusDays(7)
        }
    }

    private fun dateCell(date: LocalDate, occupied: Set<LocalDate>): LinearLayout {
        val inMonth = YearMonth.from(date) == visibleMonth
        val chosen = date == activeDay
        val today = date == LocalDate.now()
        return column().apply {
            gravity = Gravity.CENTER
            val numberColor = when {
                chosen -> Palette.paper
                !inMonth -> Palette.rule
                today -> Palette.violet
                else -> Palette.ink
            }
            val dayNumber = label(date.dayOfMonth.toString(), 15f, numberColor, chosen || today)
            dayNumber.gravity = Gravity.CENTER
            addView(dayNumber)
            val marker = label(if (date in occupied) "●" else "", 9f, if (chosen) Palette.paper else Palette.orange)
            marker.gravity = Gravity.CENTER
            addView(marker)
            if (chosen) background = rounded(Palette.violet, 11)
            else if (today && inMonth) background = rounded(Palette.lilac, 11)
            if (inMonth) {
                contentDescription = date.format(dayFormat)
                isClickable = true
                setOnClickListener {
                    activeDay = date
                    refresh()
                }
            }
        }
    }

    private fun showEntries() {
        entryList.removeAllViews()
        val entries = store.entriesFor(activeDay)
        dayTitle.text = activeDay.format(dayFormat)
        countLabel.text = "Задачи: " + entries.size
        if (entries.isEmpty()) {
            entryList.fill(label("Нет запланированных задач", 15f, Palette.subtle).apply {
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(22), dp(12), dp(22))
                background = rounded(Palette.paper, 16, Palette.rule)
            })
        }
        for (entry in entries) {
            val card = column().apply {
                background = rounded(Palette.paper, 16, Palette.rule)
                setPadding(dp(16), dp(14), dp(16), dp(12))
            }
            val top = row()
            top.weighted(label(entry.name, 18f, Palette.navy, true))
            top.addView(label(entry.start.format(clockFormat), 14f, Palette.violet, true).apply {
                setPadding(dp(8), dp(4), dp(8), dp(4))
                background = rounded(Palette.lilac, 8)
            })
            card.fill(top)
            if (entry.notes.isNotBlank()) {
                card.addView(gap(8))
                card.fill(label(entry.notes, 14f, Palette.subtle))
            }
            card.addView(gap(12))
            val buttons = row()
            buttons.weighted(action("Изменить", false).apply { setOnClickListener { openEditor(entry.number) } })
            buttons.addView(action("Удалить", false, Palette.red).apply {
                setOnClickListener { confirmRemoval(entry) }
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(8) })
            card.fill(buttons)
            entryList.fill(card)
            entryList.addView(gap(10))
        }
    }

    private fun openEditor(number: Long = 0L) {
        startActivity(Intent(this, EntryEditor::class.java).apply {
            putExtra("entry_number", number)
            putExtra("selected_day", activeDay.toString())
        })
    }

    private fun confirmRemoval(entry: AgendaEntry) {
        AlertDialog.Builder(this)
            .setTitle("Удалить задачу?")
            .setMessage(entry.name)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Удалить") { _, _ ->
                if (store.remove(entry.number)) refresh()
                else Toast.makeText(this, "Задача уже удалена", Toast.LENGTH_SHORT).show()
            }
            .show()
    }
}
