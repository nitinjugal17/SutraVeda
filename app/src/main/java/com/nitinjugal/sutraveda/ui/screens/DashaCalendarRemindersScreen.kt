package com.nitinjugal.sutraveda.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nitinjugal.sutraveda.R
import com.nitinjugal.sutraveda.engine.DashaCalendarExporter
import com.nitinjugal.sutraveda.engine.DashaShiftEvent
import com.nitinjugal.sutraveda.model.JyotishReport
import com.nitinjugal.sutraveda.notifications.DashaReminderScheduler

@Composable
fun DashaCalendarRemindersScreen(
    report: JyotishReport,
    profileName: String = "SutraVeda Chart",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var includePratyantar by rememberSaveable { mutableStateOf(false) }
    var showIcsPreview by rememberSaveable { mutableStateOf(false) }
    var leadDays by remember { mutableIntStateOf(DashaReminderScheduler.getLeadDays(context)) }
    var enabledIds by remember { mutableStateOf(DashaReminderScheduler.getEnabledIds(context)) }
    var hasNotifPerm by remember { mutableStateOf(DashaReminderScheduler.hasNotificationPermission(context)) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val events = remember(report, includePratyantar) {
        DashaCalendarExporter.extractUpcomingEvents(
            report = report,
            includePratyantar = includePratyantar,
            limit = if (includePratyantar) 30 else 18
        )
    }

    val icsContent = remember(events, profileName, leadDays) {
        DashaCalendarExporter.buildIcsContent(events, profileName, leadDays)
    }

    var pendingReminderAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        if (granted) {
            pendingReminderAction?.invoke()
            pendingReminderAction = null
        } else {
            statusBanner = "Notification permission declined. Calendar .ics export still works offline."
        }
    }

    val createIcsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/calendar")
    ) { uri ->
        if (uri != null) {
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(icsContent)
                }
                true
            }.getOrDefault(false)
            statusBanner = if (saved) {
                "Exported ${events.size} planetary shifts to calendar (.ics)."
            } else {
                "Could not write .ics file. Try sharing instead."
            }
        }
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (hasNotifPerm || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            action()
        } else {
            pendingReminderAction = action
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 820.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Calendar & Shift Reminders",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${report.lagnaSignName} Lagna • Vimshottari Transits • ${enabledIds.size} alert(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_dasha_calendar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_close_dasha_calendar),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Status Feedback Strip
                    AnimatedVisibility(visible = !statusBanner.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .clickable { statusBanner = null }
                        ) {
                            Text(
                                text = statusBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Notification Reminder Controls Card
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (hasNotifPerm) {
                                                    Icons.Filled.NotificationsActive
                                                } else {
                                                    Icons.Filled.NotificationsOff
                                                },
                                                contentDescription = null,
                                                tint = if (hasNotifPerm) {
                                                    MaterialTheme.colorScheme.secondary
                                                } else {
                                                    MaterialTheme.colorScheme.tertiary
                                                },
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = "Offline Alerts",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                        Surface(
                                            color = if (hasNotifPerm) {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.clickable(enabled = !hasNotifPerm) {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                }
                                            }
                                        ) {
                                            Text(
                                                text = if (hasNotifPerm) "Alerts Ready" else "Tap to Enable",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (hasNotifPerm) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onTertiaryContainer
                                                },
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Notify before each planetary shift:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(1, 3, 7, 14, 30).forEach { days ->
                                            FilterChip(
                                                selected = leadDays == days,
                                                onClick = {
                                                    leadDays = days
                                                    DashaReminderScheduler.setLeadDays(context, days)
                                                    // Reschedule existing enabled reminders with new lead time
                                                    if (enabledIds.isNotEmpty() && hasNotifPerm) {
                                                        events.filter { it.id in enabledIds }.forEach { ev ->
                                                            DashaReminderScheduler.scheduleReminder(context, ev, days)
                                                        }
                                                        statusBanner = "Updated active reminders to $days day(s) prior."
                                                    }
                                                },
                                                label = { Text("${days}d prior") },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                modifier = Modifier.testTag("reminder_lead_$days")
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                runWithNotificationPermission {
                                                    var scheduled = 0
                                                    events.forEach { ev ->
                                                        if (DashaReminderScheduler.scheduleReminder(context, ev, leadDays)) {
                                                            scheduled++
                                                        }
                                                    }
                                                    enabledIds = DashaReminderScheduler.getEnabledIds(context)
                                                    statusBanner = if (scheduled > 0) {
                                                        "Scheduled $scheduled reminder(s) ($leadDays day(s) prior)."
                                                    } else {
                                                        "No future shift triggers beyond $leadDays day(s) from now."
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("remind_all_shifts_button")
                                        ) {
                                            Text("Remind All", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val first = events.firstOrNull() ?: return@OutlinedButton
                                                runWithNotificationPermission {
                                                    val sent = DashaReminderScheduler.sendPreviewNotification(context, first, leadDays)
                                                    statusBanner = if (sent) {
                                                        "Preview notification sent for ${first.periodLabel}."
                                                    } else {
                                                        "Enable notification permission to preview alerts."
                                                    }
                                                }
                                            },
                                            modifier = Modifier.testTag("send_test_dasha_notification")
                                        ) {
                                            Text("Test", maxLines = 1)
                                        }
                                        if (enabledIds.isNotEmpty()) {
                                            OutlinedButton(
                                                onClick = {
                                                    DashaReminderScheduler.cancelAll(context)
                                                    enabledIds = emptySet()
                                                    statusBanner = "Cleared all scheduled Dasha reminders."
                                                },
                                                modifier = Modifier.testTag("clear_all_reminders_button")
                                            ) {
                                                Text("Clear", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Batch .ics Calendar Export Card
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CalendarMonth,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text("Calendar Export (.ics)", style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = "${events.size} upcoming shift(s) with ${leadDays}d VALARM reminders",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    FilterChip(
                                        selected = includePratyantar,
                                        onClick = { includePratyantar = !includePratyantar },
                                        label = {
                                            Text(
                                                if (includePratyantar) "Includes Pratyantardasha shifts"
                                                else "Major Shifts Only (MD / AD)"
                                            )
                                        },
                                        modifier = Modifier.testTag("toggle_include_pratyantar")
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                val safeName = profileName
                                                    .lowercase()
                                                    .replace(Regex("[^a-z0-9]+"), "_")
                                                    .trim('_')
                                                    .ifBlank { "sutraveda" }
                                                createIcsLauncher.launch("${safeName}_vimshottari_dashas.ics")
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("export_ics_file_button")
                                        ) {
                                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Save .ics")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val intent = DashaCalendarExporter.createShareIcsTextIntent(icsContent, profileName)
                                                runCatching {
                                                    context.startActivity(Intent.createChooser(intent, "Share Dasha Calendar (.ics)"))
                                                }.onFailure {
                                                    statusBanner = "No app available to share calendar data."
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("share_ics_button")
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Share .ics")
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable { showIcsPreview = !showIcsPreview }
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (showIcsPreview) "Hide .ics preview" else "Preview .ics output",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Icon(
                                            imageVector = if (showIcsPreview) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    AnimatedVisibility(visible = showIcsPreview) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = icsContent.take(1400),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Upcoming Shifts Section Header
                        item {
                            Text(
                                text = "Upcoming Planetary Shifts (${events.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        items(events, key = { it.id }) { event ->
                            DashaShiftEventCard(
                                event = event,
                                currentDecimalYear = report.currentDecimalYear,
                                isReminderEnabled = event.id in enabledIds,
                                onToggleReminder = { shouldEnable ->
                                    if (shouldEnable) {
                                        runWithNotificationPermission {
                                            val ok = DashaReminderScheduler.scheduleReminder(context, event, leadDays)
                                            enabledIds = DashaReminderScheduler.getEnabledIds(context)
                                            statusBanner = if (ok) {
                                                "Alert set for ${event.periodLabel} ($leadDays day(s) before ${event.startDateStr})."
                                            } else {
                                                "Shift starts within $leadDays day(s); pick a shorter lead time."
                                            }
                                        }
                                    } else {
                                        DashaReminderScheduler.cancelReminder(context, event.id)
                                        enabledIds = DashaReminderScheduler.getEnabledIds(context)
                                        statusBanner = "Removed reminder for ${event.periodLabel}."
                                    }
                                },
                                onAddToCalendar = {
                                    val intent = DashaCalendarExporter.createCalendarInsertIntent(event, profileName)
                                    runCatching {
                                        context.startActivity(intent)
                                    }.onFailure {
                                        statusBanner = "No calendar app found. Use Save .ics instead."
                                    }
                                }
                            )
                        }

                        item { Spacer(Modifier.height(12.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashaShiftEventCard(
    event: DashaShiftEvent,
    currentDecimalYear: Double,
    isReminderEnabled: Boolean,
    onToggleReminder: (Boolean) -> Unit,
    onAddToCalendar: () -> Unit
) {
    val countdown = DashaCalendarExporter.countdownLabel(event, currentDecimalYear)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (event.isMajorShift) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (event.isMajorShift) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = event.typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (event.isMajorShift) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = countdown,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${event.startDateStr} – ${event.endDateStr} • ${event.durationLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = event.prediction,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onAddToCalendar,
                    modifier = Modifier.testTag("add_calendar_${event.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Add to Calendar")
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isReminderEnabled) "Alert On" else "Remind",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isReminderEnabled) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Switch(
                        checked = isReminderEnabled,
                        onCheckedChange = onToggleReminder,
                        modifier = Modifier.testTag("reminder_toggle_${event.id}")
                    )
                }
            }
        }
    }
}
