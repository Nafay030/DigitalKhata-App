package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AttendanceEntity
import com.example.data.AttendanceStatus
import com.example.data.StaffEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InitialAvatar
import com.example.ui.theme.KhataAmberBright
import com.example.ui.theme.KhataGreenBright
import com.example.ui.theme.KhataNavy
import com.example.ui.theme.KhataRedBright
import com.example.ui.theme.khataColors
import com.example.util.Formatters
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

internal fun dateKeyFromYmd(year: Int, monthZeroBased: Int, day: Int): String {
    return String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, day)
}

internal fun monthKeyPrefix(year: Int, monthZeroBased: Int): String {
    return String.format(Locale.US, "%04d-%02d-", year, monthZeroBased + 1)
}

internal fun parseDateKeyYmd(dateKey: String): Triple<Int, Int, Int> {
    val parts = dateKey.split("-")
    val cal = Calendar.getInstance()
    if (parts.size == 3) {
        val y = parts[0].toIntOrNull()
        val m = parts[1].toIntOrNull()
        val d = parts[2].toIntOrNull()
        if (y != null && m != null && d != null && m in 1..12 && d in 1..31) {
            return Triple(y, m - 1, d)
        }
    }
    return Triple(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
}

internal fun shiftDateKey(dateKey: String, deltaDays: Int): String {
    val (y, m, d) = parseDateKeyYmd(dateKey)
    val cal = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, y)
        set(Calendar.MONTH, m)
        set(Calendar.DAY_OF_MONTH, d)
        add(Calendar.DAY_OF_MONTH, deltaDays)
    }
    return dateKeyFromYmd(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH),
        cal.get(Calendar.DAY_OF_MONTH)
    )
}

internal fun formatMonthYearLabel(year: Int, monthZeroBased: Int): String {
    val cal = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
}

internal fun formatShortMonthLabel(year: Int, monthZeroBased: Int): String {
    val cal = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return SimpleDateFormat("MMM", Locale.US).format(cal.time)
}

internal fun formatFriendlyDateKey(dateKey: String, todayKey: String = Formatters.todayDateKey()): String {
    val (y, m, d) = parseDateKeyYmd(dateKey)
    val cal = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, y)
        set(Calendar.MONTH, m)
        set(Calendar.DAY_OF_MONTH, d)
    }
    val formatted = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(cal.time)
    return if (dateKey == todayKey) "Today · $formatted" else formatted
}

private data class DayCounts(val present: Int, val absent: Int, val leave: Int)

@Composable
fun StaffAttendanceCalendarContent(
    staffList: List<StaffEntity>,
    allAttendance: List<AttendanceEntity>,
    selectedStaffId: Long?,
    onSelectStaff: (Long?) -> Unit,
    selectedDateKey: String,
    onSelectDateKey: (String) -> Unit,
    onMarkAttendance: (staffId: Long, status: String, dateKey: String) -> Unit,
    onClearAttendance: (staffId: Long, dateKey: String) -> Unit,
    onAddStaff: () -> Unit,
    onEditStaff: (StaffEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val todayKey = Formatters.todayDateKey()
    val (todayYear, todayMonth, _) = remember(todayKey) { parseDateKeyYmd(todayKey) }
    val (initialYear, initialMonth, _) = remember(selectedDateKey) { parseDateKeyYmd(selectedDateKey) }

    var displayYear by remember(selectedDateKey) { mutableIntStateOf(initialYear) }
    var displayMonth by remember(selectedDateKey) { mutableIntStateOf(initialMonth) }

    val selectedStaff = remember(staffList, selectedStaffId) {
        selectedStaffId?.let { id -> staffList.firstOrNull { it.id == id } }
    }
    val activeStaffIds = remember(staffList) { staffList.map { it.id }.toSet() }
    val currentMonthPrefix = remember(displayYear, displayMonth) { monthKeyPrefix(displayYear, displayMonth) }
    val isCurrentMonth = displayYear == todayYear && displayMonth == todayMonth

    val firstDayOffsetAndCount = remember(displayYear, displayMonth) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val offset = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0..6
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        offset to daysInMonth
    }
    val (firstDayOffset, daysInMonth) = firstDayOffsetAndCount
    val weekCount = remember(firstDayOffset, daysInMonth) {
        (firstDayOffset + daysInMonth + 6) / 7
    }

    // Lookup maps scoped to the currently displayed month and active staff
    val monthAttendance = remember(allAttendance, currentMonthPrefix, activeStaffIds) {
        allAttendance.filter { it.dateKey.startsWith(currentMonthPrefix) && it.staffId in activeStaffIds }
    }
    val teamDayCounts = remember(monthAttendance) {
        monthAttendance.groupBy { it.dateKey }.mapValues { (_, list) ->
            DayCounts(
                present = list.count { it.status == AttendanceStatus.PRESENT },
                absent = list.count { it.status == AttendanceStatus.ABSENT },
                leave = list.count { it.status == AttendanceStatus.LEAVE }
            )
        }
    }
    val selectedStaffMonthStatus = remember(monthAttendance, selectedStaff) {
        val id = selectedStaff?.id ?: return@remember emptyMap()
        monthAttendance.filter { it.staffId == id }.associate { it.dateKey to it.status }
    }
    val selectedDateAttendanceByStaff = remember(allAttendance, selectedDateKey) {
        allAttendance.filter { it.dateKey == selectedDateKey }.associate { it.staffId to it.status }
    }

    // Monthly totals for either the selected member or the whole team
    val summaryPresent: Int
    val summaryAbsent: Int
    val summaryLeave: Int
    if (selectedStaff != null) {
        summaryPresent = selectedStaffMonthStatus.values.count { it == AttendanceStatus.PRESENT }
        summaryAbsent = selectedStaffMonthStatus.values.count { it == AttendanceStatus.ABSENT }
        summaryLeave = selectedStaffMonthStatus.values.count { it == AttendanceStatus.LEAVE }
    } else {
        summaryPresent = monthAttendance.count { it.status == AttendanceStatus.PRESENT }
        summaryAbsent = monthAttendance.count { it.status == AttendanceStatus.ABSENT }
        summaryLeave = monthAttendance.count { it.status == AttendanceStatus.LEAVE }
    }
    val totalMarked = summaryPresent + summaryAbsent + summaryLeave
    val attendanceRatePct = if (totalMarked > 0) ((summaryPresent * 100f) / totalMarked).toInt() else null

    val stepMonth: (Int) -> Unit = { delta ->
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, delta)
        }
        displayYear = cal.get(Calendar.YEAR)
        displayMonth = cal.get(Calendar.MONTH)
    }

    if (staffList.isEmpty()) {
        EmptyStateView(
            icon = Icons.Filled.Badge,
            title = "No staff members yet",
            subtitle = "Add your team members first to track monthly presents, absents, and leaves on the calendar.",
            actionLabel = "Add Staff Member",
            onAction = onAddStaff,
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
    ) {
        // Horizontal staff selector chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                item {
                    StaffSelectorChip(
                        label = "All Staff",
                        selected = selectedStaff == null,
                        onClick = { onSelectStaff(null) },
                        modifier = Modifier.testTag("calendar_filter_all")
                    )
                }
                items(staffList, key = { it.id }) { staff ->
                    StaffSelectorChip(
                        label = staff.name,
                        selected = selectedStaff?.id == staff.id,
                        onClick = { onSelectStaff(staff.id) },
                        modifier = Modifier.testTag("calendar_filter_staff_${staff.id}")
                    )
                }
            }
        }

        // Monthly Calendar Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    // Month Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { stepMonth(-1) },
                            modifier = Modifier.testTag("calendar_prev_month")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous month",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = formatMonthYearLabel(displayYear, displayMonth),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!isCurrentMonth || selectedDateKey != todayKey) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.khataColors.brandTint,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            displayYear = todayYear
                                            displayMonth = todayMonth
                                            onSelectDateKey(todayKey)
                                        }
                                        .testTag("calendar_today_button")
                                ) {
                                    Text(
                                        text = "Today",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.khataColors.brandAccent,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { stepMonth(1) },
                            modifier = Modifier.testTag("calendar_next_month")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next month",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Weekday headers
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dayName ->
                            Text(
                                text = dayName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.khataColors.textMuted,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Month day grid
                    for (week in 0 until weekCount) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (dow in 0 until 7) {
                                val cellIndex = week * 7 + dow
                                val dayNum = cellIndex - firstDayOffset + 1
                                if (dayNum in 1..daysInMonth) {
                                    val cellDateKey = dateKeyFromYmd(displayYear, displayMonth, dayNum)
                                    val isSelected = cellDateKey == selectedDateKey
                                    val isToday = cellDateKey == todayKey
                                    if (selectedStaff != null) {
                                        SingleStaffDayCell(
                                            dayNum = dayNum,
                                            status = selectedStaffMonthStatus[cellDateKey],
                                            isToday = isToday,
                                            isSelected = isSelected,
                                            onClick = { onSelectDateKey(cellDateKey) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("calendar_day_$cellDateKey")
                                        )
                                    } else {
                                        TeamDayCell(
                                            dayNum = dayNum,
                                            counts = teamDayCounts[cellDateKey],
                                            isToday = isToday,
                                            isSelected = isSelected,
                                            onClick = { onSelectDateKey(cellDateKey) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("calendar_day_$cellDateKey")
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).height(48.dp))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Legend strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendDot(KhataGreenBright, "Present")
                        LegendDot(KhataRedBright, "Absent")
                        LegendDot(KhataAmberBright, "Leave")
                    }
                }
            }
        }

        // Monthly Summary Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    val monthShort = formatShortMonthLabel(displayYear, displayMonth)
                    Text(
                        text = if (selectedStaff != null) "${selectedStaff.name} · $monthShort Summary" else "Team Summary · $monthShort",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalendarStatTile("Present", summaryPresent.toString(), KhataGreenBright, Modifier.weight(1f))
                        CalendarStatTile("Absent", summaryAbsent.toString(), KhataRedBright, Modifier.weight(1f))
                        CalendarStatTile("Leave", summaryLeave.toString(), KhataAmberBright, Modifier.weight(1f))
                        CalendarStatTile(
                            label = "Rate",
                            value = if (attendanceRatePct != null) "$attendanceRatePct%" else "—",
                            accent = MaterialTheme.khataColors.brandAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Selected Date Editor Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatFriendlyDateKey(selectedDateKey, todayKey),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (selectedStaff == null && staffList.isNotEmpty()) {
                    val allMarkedPresent = staffList.all {
                        selectedDateAttendanceByStaff[it.id] == AttendanceStatus.PRESENT
                    }
                    if (!allMarkedPresent) {
                        TextButton(
                            onClick = {
                                staffList.forEach { staff ->
                                    onMarkAttendance(staff.id, AttendanceStatus.PRESENT, selectedDateKey)
                                }
                            },
                            modifier = Modifier.testTag("calendar_mark_all_present")
                        ) {
                            Icon(
                                Icons.Filled.DoneAll,
                                contentDescription = null,
                                tint = KhataGreenBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "All Present",
                                color = KhataGreenBright,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        // Selected Date Quick Actions
        if (selectedStaff != null) {
            item {
                val currentStatus = selectedDateAttendanceByStaff[selectedStaff.id]
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            InitialAvatar(
                                name = selectedStaff.name,
                                bgColor = MaterialTheme.khataColors.avatarCool,
                                textColor = if (MaterialTheme.khataColors.isDark) Color(0xFFCBD5E1) else KhataNavy,
                                size = 40.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    selectedStaff.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = when (currentStatus) {
                                        AttendanceStatus.PRESENT -> "Marked Present"
                                        AttendanceStatus.ABSENT -> "Marked Absent"
                                        AttendanceStatus.LEAVE -> "Marked on Leave"
                                        else -> "Not marked yet"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when (currentStatus) {
                                        AttendanceStatus.PRESENT -> KhataGreenBright
                                        AttendanceStatus.ABSENT -> KhataRedBright
                                        AttendanceStatus.LEAVE -> KhataAmberBright
                                        else -> MaterialTheme.khataColors.textMuted
                                    }
                                )
                            }
                            IconButton(
                                onClick = { onEditStaff(selectedStaff) },
                                modifier = Modifier.testTag("calendar_edit_staff_${selectedStaff.id}")
                            ) {
                                Icon(
                                    Icons.Filled.Edit,
                                    contentDescription = "Edit staff member",
                                    tint = MaterialTheme.khataColors.brandAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (currentStatus != null) {
                                OutlinedButton(
                                    onClick = { onClearAttendance(selectedStaff.id, selectedDateKey) },
                                    border = BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("calendar_clear_status")
                                ) {
                                    Icon(
                                        Icons.Filled.EventBusy,
                                        contentDescription = "Clear status",
                                        tint = MaterialTheme.khataColors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        "Clear",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.khataColors.textSecondary
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusChoiceButton(
                                label = "Present",
                                selected = currentStatus == AttendanceStatus.PRESENT,
                                accent = KhataGreenBright,
                                icon = Icons.Filled.Check,
                                onClick = {
                                    if (currentStatus == AttendanceStatus.PRESENT) {
                                        onClearAttendance(selectedStaff.id, selectedDateKey)
                                    } else {
                                        onMarkAttendance(selectedStaff.id, AttendanceStatus.PRESENT, selectedDateKey)
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("calendar_mark_present")
                            )
                            StatusChoiceButton(
                                label = "Absent",
                                selected = currentStatus == AttendanceStatus.ABSENT,
                                accent = KhataRedBright,
                                icon = Icons.Filled.Close,
                                onClick = {
                                    if (currentStatus == AttendanceStatus.ABSENT) {
                                        onClearAttendance(selectedStaff.id, selectedDateKey)
                                    } else {
                                        onMarkAttendance(selectedStaff.id, AttendanceStatus.ABSENT, selectedDateKey)
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("calendar_mark_absent")
                            )
                            StatusChoiceButton(
                                label = "Leave",
                                selected = currentStatus == AttendanceStatus.LEAVE,
                                accent = KhataAmberBright,
                                icon = Icons.Filled.EventBusy,
                                onClick = {
                                    if (currentStatus == AttendanceStatus.LEAVE) {
                                        onClearAttendance(selectedStaff.id, selectedDateKey)
                                    } else {
                                        onMarkAttendance(selectedStaff.id, AttendanceStatus.LEAVE, selectedDateKey)
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("calendar_mark_leave")
                            )
                        }
                    }
                }
            }
        } else {
            items(staffList, key = { it.id }) { staff ->
                val status = selectedDateAttendanceByStaff[staff.id]
                val monthShort = formatShortMonthLabel(displayYear, displayMonth)
                val pCount = monthAttendance.count { it.staffId == staff.id && it.status == AttendanceStatus.PRESENT }
                val aCount = monthAttendance.count { it.staffId == staff.id && it.status == AttendanceStatus.ABSENT }
                val lCount = monthAttendance.count { it.staffId == staff.id && it.status == AttendanceStatus.LEAVE }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectStaff(staff.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InitialAvatar(
                            name = staff.name,
                            bgColor = MaterialTheme.khataColors.avatarCool,
                            textColor = if (MaterialTheme.khataColors.isDark) Color(0xFFCBD5E1) else KhataNavy,
                            size = 40.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                staff.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$monthShort: ${pCount}P · ${aCount}A · ${lCount}L",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.khataColors.textSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            CalendarAttendancePill("P", status == AttendanceStatus.PRESENT, KhataGreenBright) {
                                if (status == AttendanceStatus.PRESENT) onClearAttendance(staff.id, selectedDateKey)
                                else onMarkAttendance(staff.id, AttendanceStatus.PRESENT, selectedDateKey)
                            }
                            CalendarAttendancePill("A", status == AttendanceStatus.ABSENT, KhataRedBright) {
                                if (status == AttendanceStatus.ABSENT) onClearAttendance(staff.id, selectedDateKey)
                                else onMarkAttendance(staff.id, AttendanceStatus.ABSENT, selectedDateKey)
                            }
                            CalendarAttendancePill("L", status == AttendanceStatus.LEAVE, KhataAmberBright) {
                                if (status == AttendanceStatus.LEAVE) onClearAttendance(staff.id, selectedDateKey)
                                else onMarkAttendance(staff.id, AttendanceStatus.LEAVE, selectedDateKey)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffSelectorChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) MaterialTheme.khataColors.brandFill else MaterialTheme.colorScheme.surface,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.khataColors.divider),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(38.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (selected) Color.White else MaterialTheme.khataColors.textSecondary,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SingleStaffDayCell(
    dayNum: Int,
    status: String?,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (status) {
        AttendanceStatus.PRESENT -> KhataGreenBright
        AttendanceStatus.ABSENT -> KhataRedBright
        AttendanceStatus.LEAVE -> KhataAmberBright
        else -> null
    }
    val bgColor = when {
        accent != null -> accent.copy(alpha = if (isSelected) 0.26f else 0.16f)
        isSelected -> MaterialTheme.khataColors.brandTint
        else -> Color.Transparent
    }
    val borderColor = when {
        isSelected -> accent ?: MaterialTheme.khataColors.brandAccent
        isToday -> MaterialTheme.khataColors.brandAccent.copy(alpha = 0.7f)
        else -> Color.Transparent
    }
    val borderWidth = if (isSelected) 2.dp else if (isToday) 1.dp else 0.dp

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .then(
                if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, RoundedCornerShape(10.dp))
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(
                text = dayNum.toString(),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (isToday || isSelected || status != null) FontWeight.Bold else FontWeight.Medium,
                    color = when {
                        accent != null -> accent
                        isToday -> MaterialTheme.khataColors.brandAccent
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            )
            if (status != null) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent ?: MaterialTheme.khataColors.textSecondary
                    )
                )
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun TeamDayCell(
    dayNum: Int,
    counts: DayCounts?,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isSelected -> MaterialTheme.khataColors.brandTint
        counts != null && counts.absent > 0 -> KhataRedBright.copy(alpha = 0.08f)
        counts != null && counts.present > 0 -> KhataGreenBright.copy(alpha = 0.08f)
        else -> Color.Transparent
    }
    val borderColor = when {
        isSelected -> MaterialTheme.khataColors.brandAccent
        isToday -> MaterialTheme.khataColors.brandAccent.copy(alpha = 0.65f)
        else -> Color.Transparent
    }
    val borderWidth = if (isSelected) 2.dp else if (isToday) 1.dp else 0.dp

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .then(
                if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, RoundedCornerShape(10.dp))
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(
                text = dayNum.toString(),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isToday || isSelected) MaterialTheme.khataColors.brandAccent else MaterialTheme.colorScheme.onSurface
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            if (counts != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (counts.present > 0) MiniCountBadge(counts.present, KhataGreenBright)
                    if (counts.absent > 0) MiniCountBadge(counts.absent, KhataRedBright)
                    if (counts.leave > 0) MiniCountBadge(counts.leave, KhataAmberBright)
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun MiniCountBadge(count: Int, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.18f))
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.khataColors.textSecondary
        )
    }
}

@Composable
private fun CalendarStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.11f))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                color = accent,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.khataColors.textSecondary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun StatusChoiceButton(
    label: String,
    selected: Boolean,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else MaterialTheme.khataColors.divider),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) accent else MaterialTheme.khataColors.chipBg,
            contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
        modifier = modifier.height(48.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1)
    }
}

@Composable
internal fun CalendarAttendancePill(
    letter: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) activeColor else MaterialTheme.khataColors.chipBg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter,
            style = MaterialTheme.typography.labelMedium.copy(
                color = if (active) Color.White else MaterialTheme.khataColors.textSecondary,
                fontWeight = FontWeight.Bold
            )
        )
    }
}
