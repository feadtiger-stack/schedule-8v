package com.gleb.schedule8v

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Calendar

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Immediately sync widget whenever user opens the app
        ScheduleWidgetProvider.updateAllWidgets(this)
        ScheduleWidgetProvider.scheduleNextMinuteTick(this)

        val dp = resources.displayMetrics.density
        fun Int.dp(): Int = (this * dp).toInt()

        val root = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0D1017"))
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dp(), 20.dp(), 16.dp(), 28.dp())
        }
        root.addView(container)

        val title = TextView(this).apply {
            text = "Расписание 8В"
            textSize = 24f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
        }
        container.addView(title)

        val subtitle = TextView(this).apply {
            text = "Samsung Galaxy A25 5G • Виджет на главный экран"
            textSize = 13f
            setTextColor(Color.parseColor("#8C99B2"))
            setPadding(0, 4.dp(), 0, 14.dp())
        }
        container.addView(subtitle)

        val refreshBtn = Button(this).apply {
            text = "Обновить виджет сейчас"
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#3B73F6"))
                cornerRadius = 14.dp().toFloat()
            }
            setOnClickListener {
                ScheduleWidgetProvider.updateAllWidgets(this@MainActivity)
                ScheduleWidgetProvider.scheduleNextMinuteTick(this@MainActivity)
                recreate()
            }
        }
        container.addView(refreshBtn, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 46.dp()
        ).apply { bottomMargin = 16.dp() })

        val days = listOf(
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
            Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY
        )
        val todayDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)

        for (day in days) {
            val isToday = (day == todayDow)
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(14.dp(), 12.dp(), 14.dp(), 12.dp())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(if (isToday) "#17243D" else "#151922"))
                    setStroke(1.dp(), Color.parseColor(if (isToday) "#3B73F6" else "#242B3A"))
                    cornerRadius = 18.dp().toFloat()
                }
            }

            val dayHdr = TextView(this).apply {
                text = if (isToday) "${ScheduleData.getDayName(day)} (Сегодня)" else ScheduleData.getDayName(day)
                textSize = 16f
                setTextColor(Color.parseColor(if (isToday) "#7DA6FF" else "#DCE4F2"))
                setTypeface(null, Typeface.BOLD)
                setPadding(0, 0, 0, 8.dp())
            }
            card.addView(dayHdr)

            for (slot in ScheduleData.getLessonsForDay(day)) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, 4.dp(), 0, 4.dp())
                }
                val left = TextView(this).apply {
                    text = "${slot.number}. ${slot.subject}"
                    textSize = 14f
                    setTextColor(Color.parseColor("#F0F4FA"))
                }
                val right = TextView(this).apply {
                    text = "${slot.startFormatted()} – ${slot.endFormatted()}"
                    textSize = 13f
                    setTextColor(Color.parseColor("#9BC0FF"))
                    setTypeface(null, Typeface.BOLD)
                }
                row.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(right)
                card.addView(row)
            }

            container.addView(card, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 12.dp() })
        }

        setContentView(root)
    }
}
