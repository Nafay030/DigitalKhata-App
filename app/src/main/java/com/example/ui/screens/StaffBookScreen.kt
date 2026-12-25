package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AttendanceEntity
import com.example.data.AttendanceStatus
import com.example.data.SalaryPaymentEntity
import com.example.data.StaffEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InitialAvatar
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.KhataHorizontalBrush
import com.example.ui.theme.KhataAmberBright
import com.example.ui.theme.KhataGreenBright
import com.example.ui.theme.KhataNavy
import com.example.ui.theme.KhataRedBright
import com.example.ui.theme.khataColors
import com.example.util.Formatters

@Composable
fun StaffBookScreen(
    staffList: List<StaffEntity>,
    allAttendance: List<AttendanceEntity>,
    salaryPayments: List<SalaryPaymentEntity>,
    onBack: () -> Unit,
    onAddStaff: (name: String, role: String, phone: String, salary: Double) -> Unit,
    onUpdateStaff: (StaffEntity) -> Unit,
    onMarkAttendance: (staffId: Long, status: String, dateKey: String) -> Unit,
    onClearAttendance: (staffId: Long, dateKey: String) -> Unit,
    onPaySalary: (staff: StaffEntity, amount: Double, note: String, alsoLogExpense: Boolean) -> Unit,
    onDeleteStaff: (Long) -> Unit
) {
    val todayKey = Formatters.todayDateKey()
    var viewMode by remember { mutableIntStateOf(0) } // 0 = Daily Log, 1 = Calendar
    var selectedDateKey by remember { mutableStateOf(todayKey) }
    var calendarStaffId by remember { mutableStateOf<Long?>(null) }

    BackHandler {
        when {
            viewMode == 1 && calendarStaffId != null -> calendarStaffId = null
            viewMode == 1 -> viewMode = 0
            else -> onBack()
        }
    }

    val activeStaffIds = remember(staffList) { staffList.map { it.id }.toSet() }
    val selectedDateAttendanceMap = remember(allAttendance, selectedDateKey) {
        allAttendance.filter { it.dateKey == selectedDateKey }.associate { it.staffId to it.status }
    }
    val (selYear, selMonth, _) = remember(selectedDateKey) { parseDateKeyYmd(selectedDateKey) }
    val selMonthPrefix = remember(selYear, selMonth) { monthKeyPrefix(selYear, selMonth) }
    val selMonthShort = remember(selYear, selMonth) { formatShortMonthLabel(selYear, selMonth) }
    val monthlyAttendanceByStaff = remember(allAttendance, selMonthPrefix, activeStaffIds) {
        allAttendance
            .filter { it.dateKey.startsWith(selMonthPrefix) && it.staffId in activeStaffIds }
            .groupBy { it.staffId }
    }

    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Present, 2=Absent
    var showAddStaffDialog by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<StaffEntity?>(null) }
    var showPayrollDialog by remember { mutableStateOf(false) }
    var payingStaff by remember { mutableStateOf<StaffEntity?>(null) }

    val presentCount = staffList.count { selectedDateAttendanceMap[it.id] == AttendanceStatus.PRESENT }
    val absentCount = staffList.count { selectedDateAttendanceMap[it.id] == AttendanceStatus.ABSENT }
    val totalSalary = staffList.sumOf { it.monthlySalary }

    val filteredStaff = remember(staffList, selectedDateAttendanceMap, filterTab) {
        when (filterTab) {
            1 -> staffList.filter { selectedDateAttendanceMap[it.id] == AttendanceStatus.PRESENT }
            2 -> staffList.filter { selectedDateAttendanceMap[it.id] == AttendanceStatus.ABSENT }
            else -> staffList
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        KhataGradientHeader(
            title = "Staff Book",
            onBack = {
                when {
                    viewMode == 1 && calendarStaffId != null -> calendarStaffId = null
                    viewMode == 1 -> viewMode = 0
                    else -> onBack()
                }
            },
            bottomPadding = 16.dp,
            actions = {
                IconButton(
                    onClick = { viewMode = if (viewMode == 0) 1 else 0 },
                    modifier = Modifier.testTag("toggle_staff_calendar_button")
                ) {
                    Icon(
                        imageVector = if (viewMode == 0) Icons.Filled.CalendarMonth else Icons.Filled.FormatListBulleted,
                        contentDescription = if (viewMode == 0) "Open attendance calendar" else "Open daily log",
                        tint = Color.White
                    )
                }
                IconButton(onClick = { showAddStaffDialog = true }, modifier = Modifier.testTag("add_staff_button")) {
                    Icon(Icons.Filled.Add, contentDescription = "Add staff", tint = Color.White)
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Mode Segmented Switcher: Daily Log vs Calendar
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.khataColors.chipBg,
                border = BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ModeSegmentButton(
                        label = "Daily Log",
                        icon = Icons.Filled.FormatListBulleted,
                        selected = viewMode == 0,
                        onClick = { viewMode = 0 },
                        modifier = Modifier.weight(1f).testTag("staff_tab_daily")
                    )
                    ModeSegmentButton(
                        label = "Calendar",
                        icon = Icons.Filled.CalendarMonth,
                        selected = viewMode == 1,
                        onClick = { viewMode = 1 },
                        modifier = Modifier.weight(1f).testTag("staff_tab_calendar")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (viewMode == 1) {
                StaffAttendanceCalendarContent(
                    staffList = staffList,
                    allAttendance = allAttendance,
                    selectedStaffId = calendarStaffId,
                    onSelectStaff = { calendarStaffId = it },
                    selectedDateKey = selectedDateKey,
                    onSelectDateKey = { selectedDateKey = it },
                    onMarkAttendance = onMarkAttendance,
                    onClearAttendance = onClearAttendance,
                    onAddStaff = { showAddStaffDialog = true },
                    onEditStaff = { editingStaff = it },
                    modifier = Modifier.weight(1f)
                )
            } else {
                // Brand "Staff Overview" Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            6.dp,
                            RoundedCornerShape(18.dp),
                            ambientColor = MaterialTheme.khataColors.brandAccent.copy(alpha = 0.25f)
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .background(KhataHorizontalBrush)
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    "Staff Overview",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    "Manage attendance and payroll",
                                    style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.88f))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Badge, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OverviewMiniBox("TOTAL", staffList.size.toString(), Modifier.weight(1f))
                            OverviewMiniBox("PRESENT", presentCount.toString(), Modifier.weight(1f))
                            OverviewMiniBox("SALARY", Formatters.formatCompactRs(totalSalary), Modifier.weight(1.25f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Date Stepper Bar
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { selectedDateKey = shiftDateKey(selectedDateKey, -1) },
                            modifier = Modifier.testTag("daily_prev_date")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous day",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewMode = 1 }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.khataColors.brandAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = formatFriendlyDateKey(selectedDateKey, todayKey),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (selectedDateKey != todayKey) {
                                TextButton(
                                    onClick = { selectedDateKey = todayKey },
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Text(
                                        "Today",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.khataColors.brandAccent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                            IconButton(
                                onClick = { selectedDateKey = shiftDateKey(selectedDateKey, 1) },
                                modifier = Modifier.testTag("daily_next_date")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next day",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Filter Pills
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "All Staff (${staffList.size})",
                        "Present ($presentCount)",
                        "Absent ($absentCount)"
                    ).forEachIndexed { idx, label ->
                        val selected = filterTab == idx
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) MaterialTheme.khataColors.brandFill else MaterialTheme.colorScheme.surface,
                            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { filterTab = idx }
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) Color.White else MaterialTheme.khataColors.textSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (filteredStaff.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Filled.Badge,
                        title = if (staffList.isEmpty()) "No staff members yet" else "No matching staff",
                        subtitle = if (staffList.isEmpty()) {
                            "Tap the + icon at the top to add employees, track daily P/A/L attendance, and view the monthly calendar."
                        } else {
                            "No staff members are marked in this filter for ${formatFriendlyDateKey(selectedDateKey, todayKey)}."
                        },
                        actionLabel = if (staffList.isEmpty()) "Add Staff Member" else null,
                        onAction = if (staffList.isEmpty()) ({ showAddStaffDialog = true }) else null,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(filteredStaff, key = { it.id }) { staff ->
                            val status = selectedDateAttendanceMap[staff.id]
                            val due = (staff.monthlySalary - staff.paidThisMonth).coerceAtLeast(0.0)
                            val staffMonthRecords = monthlyAttendanceByStaff[staff.id].orEmpty()
                            val pMonth = staffMonthRecords.count { it.status == AttendanceStatus.PRESENT }
                            val aMonth = staffMonthRecords.count { it.status == AttendanceStatus.ABSENT }
                            val lMonth = staffMonthRecords.count { it.status == AttendanceStatus.LEAVE }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        calendarStaffId = staff.id
                                        viewMode = 1
                                    }
                                    .testTag("staff_card_${staff.id}")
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
                                        size = 42.dp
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
                                            "${staff.role} · $selMonthShort: ${pMonth}P ${aMonth}A ${lMonth}L",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.khataColors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (due > 0) "Due ${Formatters.formatRs(due)}" else "PAID",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (due > 0) MaterialTheme.khataColors.brandAccent else KhataGreenBright,
                                                fontWeight = FontWeight.Bold
                                            )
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
        }

        // Bottom Payroll Action Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Button(
                onClick = { showPayrollDialog = true },
                shape = RoundedCornerShape(14.dp),
                border = if (MaterialTheme.khataColors.isDark) BorderStroke(1.dp, Color(0xFF475569)) else null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (MaterialTheme.khataColors.isDark) Color(0xFF2D3A4D) else KhataNavy,
                    contentColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("manage_payroll_button")
            ) {
                Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Manage Payroll & Slips", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }

    if (showAddStaffDialog) {
        var name by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("Sales Associate") }
        var phone by remember { mutableStateOf("") }
        var salary by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddStaffDialog = false },
            title = { Text("Add Staff Member", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Role / Position") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = salary,
                        onValueChange = { salary = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Monthly Salary (Rs)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onAddStaff(name, role, phone, salary.toDoubleOrNull() ?: 0.0)
                            showAddStaffDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.khataColors.brandFill, contentColor = Color.White)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddStaffDialog = false }) { Text("Cancel") } }
        )
    }

    editingStaff?.let { staff ->
        var name by remember(staff.id) { mutableStateOf(staff.name) }
        var role by remember(staff.id) { mutableStateOf(staff.role) }
        var phone by remember(staff.id) { mutableStateOf(staff.phone) }
        var salary by remember(staff.id) {
            mutableStateOf(
                if (staff.monthlySalary > 0) Formatters.formatAmount(staff.monthlySalary).replace(",", "")
                else ""
            )
        }
        AlertDialog(
            onDismissRequest = { editingStaff = null },
            title = { Text("Edit Staff Member", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_staff_name_input")
                    )
                    OutlinedTextField(
                        value = role,
                        onValueChange = { role = it },
                        label = { Text("Role / Position") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = salary,
                        onValueChange = { salary = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Monthly Salary (Rs)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_staff_salary_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onUpdateStaff(
                                staff.copy(
                                    name = name.trim(),
                                    role = role.trim().ifBlank { "Staff" },
                                    phone = phone.trim(),
                                    monthlySalary = salary.toDoubleOrNull() ?: 0.0
                                )
                            )
                            editingStaff = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.khataColors.brandFill, contentColor = Color.White),
                    modifier = Modifier.testTag("save_edit_staff_button")
                ) { Text("Save Changes") }
            },
            dismissButton = { TextButton(onClick = { editingStaff = null }) { Text("Cancel") } }
        )
    }

    if (showPayrollDialog) {
        AlertDialog(
            onDismissRequest = { showPayrollDialog = false },
            title = { Text("Payroll & Salary Slips", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (staffList.isEmpty()) {
                        Text("Add staff members to manage payroll.", color = MaterialTheme.khataColors.textSecondary)
                    } else {
                        staffList.forEach { staff ->
                            val due = (staff.monthlySalary - staff.paidThisMonth).coerceAtLeast(0.0)
                            val daysPresent = allAttendance.count { it.staffId == staff.id && it.status == AttendanceStatus.PRESENT }
                            val daysAbsent = allAttendance.count { it.staffId == staff.id && it.status == AttendanceStatus.ABSENT }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(staff.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        "${daysPresent}P · ${daysAbsent}A · Due: ${Formatters.formatRs(due)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.khataColors.textSecondary
                                    )
                                }
                                TextButton(onClick = {
                                    showPayrollDialog = false
                                    payingStaff = staff
                                }) {
                                    Text("Pay", color = KhataGreenBright, fontWeight = FontWeight.Bold)
                                }
                                IconButton(
                                    onClick = {
                                        showPayrollDialog = false
                                        editingStaff = staff
                                    },
                                    modifier = Modifier.testTag("edit_staff_${staff.id}")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit staff", tint = MaterialTheme.khataColors.brandAccent, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteStaff(staff.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete staff", tint = KhataRedBright, modifier = Modifier.size(18.dp))
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.khataColors.divider)
                        }
                        if (salaryPayments.isNotEmpty()) {
                            Text("Recent Payments", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.khataColors.textMuted))
                            salaryPayments.take(3).forEach { pay ->
                                val name = staffList.firstOrNull { it.id == pay.staffId }?.name ?: "Staff"
                                Text("• $name: ${Formatters.formatRs(pay.amount)} (${Formatters.formatDateOnly(pay.timestamp)})", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPayrollDialog = false }) { Text("Close") } }
        )
    }

    payingStaff?.let { staff ->
        val due = (staff.monthlySalary - staff.paidThisMonth).coerceAtLeast(0.0)
        var amtText by remember { mutableStateOf(if (due > 0) Formatters.formatAmount(due).replace(",", "") else "") }
        var noteText by remember { mutableStateOf("Monthly Salary") }
        var logExpense by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { payingStaff = null },
            title = { Text("Pay ${staff.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amtText,
                        onValueChange = { amtText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Amount (Rs)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(value = noteText, onValueChange = { noteText = it }, label = { Text("Note") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { logExpense = !logExpense }) {
                        Checkbox(checked = logExpense, onCheckedChange = { logExpense = it })
                        Text("Also record in Expense Book", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amtText.toDoubleOrNull() ?: 0.0
                        if (amt > 0) {
                            onPaySalary(staff, amt, noteText, logExpense)
                            payingStaff = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KhataGreenBright, contentColor = Color.White)
                ) { Text("Record Payment") }
            },
            dismissButton = { TextButton(onClick = { payingStaff = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ModeSegmentButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.khataColors.brandFill else Color.Transparent,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else MaterialTheme.khataColors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (selected) Color.White else MaterialTheme.khataColors.textSecondary,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
private fun OverviewMiniBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium.copy(
                color = Color.White,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}
