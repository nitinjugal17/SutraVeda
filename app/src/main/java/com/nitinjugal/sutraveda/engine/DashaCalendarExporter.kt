package com.nitinjugal.sutraveda.engine

import android.content.Intent
import android.provider.CalendarContract
import com.nitinjugal.sutraveda.model.JyotishReport
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.floor

data class DashaShiftEvent(
    val id: String,
    val typeLabel: String,
    val title: String,
    val periodLabel: String,
    val mahaLord: String,
    val antarLord: String,
    val pratyantarLord: String?,
    val startYear: Double,
    val endYear: Double,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val startDateStr: String,
    val endDateStr: String,
    val durationLabel: String,
    val prediction: String,
    val isMajorShift: Boolean
)

/**
 * Generates chronological Vimshottari planetary transition events, RFC 5545 .ics calendar
 * exports with VALARM reminders, and zero-permission Android CalendarContract intents.
 */
object DashaCalendarExporter {

    private const val DAY_MS = 86_400_000L

    fun decimalYearToEpochMs(decimalYear: Double): Long {
        val yr = floor(decimalYear).toInt()
        val frac = (decimalYear - yr).coerceIn(0.0, 0.9999)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, yr)
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            val daysInYear = getActualMaximum(Calendar.DAY_OF_YEAR)
            val dayOffset = (frac * daysInYear).toInt().coerceIn(0, daysInYear - 1)
            add(Calendar.DAY_OF_YEAR, dayOffset)
            // Schedule at 09:00 UTC so all-day/timed reminders feel natural
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun extractUpcomingEvents(
        report: JyotishReport,
        includePratyantar: Boolean = false,
        limit: Int = 24
    ): List<DashaShiftEvent> {
        val now = report.currentDecimalYear
        val events = mutableListOf<DashaShiftEvent>()

        report.dashas.forEach { maha ->
            if (maha.startYear > now) {
                val startMs = decimalYearToEpochMs(maha.startYear)
                val endMs = decimalYearToEpochMs(maha.endYear).coerceAtLeast(startMs + DAY_MS)
                events.add(
                    DashaShiftEvent(
                        id = "vim_maha_${maha.lord}_${dateToken(startMs)}",
                        typeLabel = "Mahadasha Shift",
                        title = "${maha.lord} Mahadasha Begins",
                        periodLabel = "${maha.lord} Mahadasha",
                        mahaLord = maha.lord,
                        antarLord = maha.lord,
                        pratyantarLord = null,
                        startYear = maha.startYear,
                        endYear = maha.endYear,
                        startEpochMs = startMs,
                        endEpochMs = endMs,
                        startDateStr = maha.startDateStr,
                        endDateStr = maha.endDateStr,
                        durationLabel = DashaLifeEventsEngine.formatDurationYears(maha.durationYears),
                        prediction = maha.prediction.ifBlank {
                            "Major planetary chapter led by ${maha.lord} (${String.format(java.util.Locale.US, "%.1f", maha.durationYears)} years)."
                        },
                        isMajorShift = true
                    )
                )
            }

            maha.antardashas.forEach { antar ->
                if (antar.startYear > now) {
                    val startMs = decimalYearToEpochMs(antar.startYear)
                    val endMs = decimalYearToEpochMs(antar.endYear).coerceAtLeast(startMs + DAY_MS)
                    val topEvent = antar.lifeEvents.firstOrNull { it.favorability == "Favorable" }
                    val summaryText = buildString {
                        append(antar.prediction)
                        if (topEvent != null) {
                            append(" Focus: ${topEvent.title} — ${topEvent.guidance}")
                        }
                    }.trim()
                    events.add(
                        DashaShiftEvent(
                            id = "vim_antar_${maha.lord}_${antar.lord}_${dateToken(startMs)}",
                            typeLabel = "Antardasha Shift",
                            title = "${maha.lord}–${antar.lord} Antardasha",
                            periodLabel = "${maha.lord}–${antar.lord}",
                            mahaLord = maha.lord,
                            antarLord = antar.lord,
                            pratyantarLord = null,
                            startYear = antar.startYear,
                            endYear = antar.endYear,
                            startEpochMs = startMs,
                            endEpochMs = endMs,
                            startDateStr = antar.startDateStr,
                            endDateStr = antar.endDateStr,
                            durationLabel = "${String.format(java.util.Locale.US, "%.1f", antar.durationMonths)} mo",
                            prediction = summaryText,
                            isMajorShift = true
                        )
                    )
                }

                if (includePratyantar) {
                    val pratCount = antar.pratyantardashas.size.coerceAtLeast(1)
                    val antarSpan = (antar.endYear - antar.startYear).coerceAtLeast(0.01)
                    antar.pratyantardashas.forEachIndexed { idx, prat ->
                        val pStart = antar.startYear + (antarSpan * idx / pratCount)
                        val pEnd = antar.startYear + (antarSpan * (idx + 1) / pratCount)
                        if (pStart > now) {
                            val startMs = decimalYearToEpochMs(pStart)
                            val endMs = decimalYearToEpochMs(pEnd).coerceAtLeast(startMs + DAY_MS)
                            events.add(
                                DashaShiftEvent(
                                    id = "vim_prat_${maha.lord}_${antar.lord}_${prat.lord}_${dateToken(startMs)}",
                                    typeLabel = "Pratyantardasha",
                                    title = "${maha.lord}–${antar.lord}–${prat.lord}",
                                    periodLabel = "${maha.lord}–${antar.lord}–${prat.lord}",
                                    mahaLord = maha.lord,
                                    antarLord = antar.lord,
                                    pratyantarLord = prat.lord,
                                    startYear = pStart,
                                    endYear = pEnd,
                                    startEpochMs = startMs,
                                    endEpochMs = endMs,
                                    startDateStr = prat.startDateStr,
                                    endDateStr = prat.endDateStr,
                                    durationLabel = formatDays(endMs - startMs),
                                    prediction = "Micro planetary shift ruled by ${prat.lord} within ${maha.lord}–${antar.lord} Antardasha.",
                                    isMajorShift = false
                                )
                            )
                        }
                    }
                }
            }
        }

        return events
            .sortedBy { it.startYear }
            .take(limit)
    }

    fun countdownLabel(event: DashaShiftEvent, currentDecimalYear: Double): String {
        val diffYears = event.startYear - currentDecimalYear
        if (diffYears <= 0.0) return "Now"
        val totalDays = (diffYears * 365.25).toInt().coerceAtLeast(1)
        return when {
            totalDays < 30 -> "In ${totalDays}d"
            totalDays < 365 -> "In ${totalDays / 30}m"
            else -> {
                val y = totalDays / 365
                val m = (totalDays % 365) / 30
                if (m == 0) "In ${y}y" else "In ${y}y ${m}m"
            }
        }
    }

    fun buildIcsContent(
        events: List<DashaShiftEvent>,
        profileName: String,
        reminderDaysBefore: Int = 7
    ): String {
        val safeDays = reminderDaysBefore.coerceIn(0, 60)
        val dtStampFmt = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val stamp = dtStampFmt.format(Date())

        return buildString {
            appendLine("BEGIN:VCALENDAR")
            appendLine("VERSION:2.0")
            appendLine("PRODID:-//SutraVeda//Vimshottari Dasha Calendar//EN")
            appendLine("CALSCALE:GREGORIAN")
            appendLine("METHOD:PUBLISH")
            appendLine("X-WR-CALNAME:${escapeIcs("SutraVeda Dashas - $profileName")}")

            events.forEach { ev ->
                val startDateToken = dateToken(ev.startEpochMs)
                // All-day DTEND is exclusive (+1 day)
                val endDateToken = dateToken(ev.startEpochMs + DAY_MS)
                val desc = "${ev.typeLabel} for $profileName (${ev.startDateStr} to ${ev.endDateStr}, ${ev.durationLabel}).\n${ev.prediction}"
                appendLine("BEGIN:VEVENT")
                appendLine("UID:${ev.id}@sutraveda.local")
                appendLine("DTSTAMP:$stamp")
                appendLine("DTSTART;VALUE=DATE:$startDateToken")
                appendLine("DTEND;VALUE=DATE:$endDateToken")
                appendLine("SUMMARY:${escapeIcs(ev.title)}")
                appendLine("DESCRIPTION:${escapeIcs(desc)}")
                appendLine("CATEGORIES:Jyotish,Vimshottari Dasha")
                appendLine("STATUS:CONFIRMED")
                if (safeDays > 0) {
                    appendLine("BEGIN:VALARM")
                    appendLine("ACTION:DISPLAY")
                    appendLine("DESCRIPTION:${escapeIcs("Upcoming: ${ev.title} starts in $safeDays day(s)")}")
                    appendLine("TRIGGER:-P${safeDays}D")
                    appendLine("END:VALARM")
                }
                appendLine("END:VEVENT")
            }

            appendLine("END:VCALENDAR")
        }
    }

    fun createCalendarInsertIntent(event: DashaShiftEvent, profileName: String): Intent {
        val desc = "${event.typeLabel} for $profileName (${event.startDateStr} – ${event.endDateStr}, ${event.durationLabel}).\n\n${event.prediction}"
        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "${event.title} (SutraVeda)")
            putExtra(CalendarContract.Events.DESCRIPTION, desc)
            putExtra(CalendarContract.Events.ALL_DAY, true)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.startEpochMs)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.startEpochMs + DAY_MS)
        }
    }

    fun createShareIcsTextIntent(icsContent: String, profileName: String): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/calendar"
            putExtra(Intent.EXTRA_SUBJECT, "SutraVeda Vimshottari Dasha Calendar – $profileName")
            putExtra(Intent.EXTRA_TEXT, icsContent)
        }
    }

    fun escapeIcs(text: String): String = text
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\r\n", "\\n")
        .replace("\n", "\\n")

    private fun dateToken(epochMs: Long): String {
        val fmt = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(epochMs))
    }

    private fun formatDays(spanMs: Long): String {
        val days = (abs(spanMs) / DAY_MS).toInt().coerceAtLeast(1)
        return if (days >= 60) "${days / 30} mo" else "${days}d"
    }
}
