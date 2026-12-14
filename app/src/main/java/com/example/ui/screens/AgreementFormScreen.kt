package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AgreementStatus
import com.example.data.RentalAgreement
import com.example.data.RentalTerms
import com.example.data.VehicleCategory
import com.example.data.formatRm
import com.example.ui.AgreementsViewModel
import com.example.ui.components.SignaturePadDialog
import com.example.ui.components.SignaturePreviewBox
import com.example.ui.components.vehicleCategoryIcon
import com.example.ui.theme.MonoFontFamily
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class ActiveDateTarget { TAKEN, RETURN }
private enum class ActiveTimeTarget { TAKEN, RETURN }
private enum class ActiveSignTarget { HIRER, AUTHORISED }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgreementFormScreen(
    viewModel: AgreementsViewModel,
    editingAgreementId: String?,
    onBack: () -> Unit,
    onSaved: (String) -> Unit
) {
    val existing = remember(editingAgreementId) {
        editingAgreementId?.let { viewModel.findAgreement(it) }
    }
    val isEditing = existing != null

    val todayFormatted = remember {
        SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())
    }
    val tomorrowFormatted = remember {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        SimpleDateFormat("dd/MM/yyyy", Locale.US).format(cal.time)
    }
    val currentTimeFormatted = remember {
        SimpleDateFormat("hh:mm a", Locale.US).format(Date())
    }
    val currentYear = remember {
        SimpleDateFormat("yyyy", Locale.US).format(Date())
    }
    val defaultAuthName = remember {
        Firebase.auth.currentUser?.displayName ?: "Staff"
    }

    var serialNumber by remember(existing) {
        mutableStateOf(existing?.serialNumber ?: viewModel.suggestNextSerialNumber())
    }
    var yearText by remember(existing) {
        mutableStateOf(existing?.yearText ?: currentYear)
    }
    var hirerName by remember(existing) { mutableStateOf(existing?.hirerName ?: "") }
    var hirerAddress by remember(existing) { mutableStateOf(existing?.hirerAddress ?: "") }
    var icOrPassportNo by remember(existing) { mutableStateOf(existing?.icOrPassportNo ?: "") }
    var telephoneNo by remember(existing) { mutableStateOf(existing?.telephoneNo ?: "") }
    var drivingLicenseNo by remember(existing) { mutableStateOf(existing?.drivingLicenseNo ?: "") }
    var licenseClass by remember(existing) { mutableStateOf(existing?.licenseClass ?: "D") }
    var hotelName by remember(existing) { mutableStateOf(existing?.hotelName ?: "") }
    var roomNo by remember(existing) { mutableStateOf(existing?.roomNo ?: "") }

    var takenDate by remember(existing) { mutableStateOf(existing?.takenDate ?: todayFormatted) }
    var takenTime by remember(existing) { mutableStateOf(existing?.takenTime ?: currentTimeFormatted) }
    var returnDate by remember(existing) { mutableStateOf(existing?.returnDate ?: tomorrowFormatted) }
    var returnTime by remember(existing) { mutableStateOf(existing?.returnTime ?: currentTimeFormatted) }
    var days by remember(existing) { mutableLongStateOf(existing?.days ?: 1L) }

    var vehicleCategory by remember(existing) {
        mutableStateOf(existing?.categoryEnum() ?: VehicleCategory.CAR)
    }
    var vehicleModel by remember(existing) { mutableStateOf(existing?.vehicleModel ?: "") }
    var registrationNo by remember(existing) { mutableStateOf(existing?.registrationNo ?: "") }
    var dailyRateText by remember(existing) {
        mutableStateOf(if (existing != null && existing.dailyRateRm > 0) existing.dailyRateRm.toString() else "120.00")
    }
    var depositText by remember(existing) {
        mutableStateOf(if (existing != null && existing.depositRm > 0) existing.depositRm.toString() else "200.00")
    }
    var totalOverrideText by remember(existing) {
        mutableStateOf(if (existing != null) String.format(Locale.US, "%.2f", existing.totalRm) else "120.00")
    }
    var autoCalculateTotal by remember(existing) { mutableStateOf(existing == null) }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var termsAccepted by remember(existing) { mutableStateOf(existing?.termsAccepted ?: false) }
    var hirerSignature by remember(existing) { mutableStateOf(existing?.hirerSignature ?: "") }
    var authorisedSignature by remember(existing) { mutableStateOf(existing?.authorisedSignature ?: "") }
    var authorisedName by remember(existing) { mutableStateOf(existing?.authorisedName ?: defaultAuthName) }

    var showTermsExpanded by remember { mutableStateOf(false) }
    var activeDateTarget by remember { mutableStateOf<ActiveDateTarget?>(null) }
    var activeTimeTarget by remember { mutableStateOf<ActiveTimeTarget?>(null) }
    var activeSignTarget by remember { mutableStateOf<ActiveSignTarget?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val mutationBusy by viewModel.mutationBusy.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(days, dailyRateText, autoCalculateTotal) {
        if (autoCalculateTotal) {
            val rate = dailyRateText.toDoubleOrNull() ?: 0.0
            totalOverrideText = String.format(Locale.US, "%.2f", days * rate)
        }
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    if (activeDateTarget != null) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { activeDateTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            val formatted = fmt.format(Date(millis))
                            if (activeDateTarget == ActiveDateTarget.TAKEN) {
                                takenDate = formatted
                            } else {
                                returnDate = formatted
                            }
                        }
                        activeDateTarget = null
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { activeDateTarget = null }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (activeTimeTarget != null) {
        val now = Calendar.getInstance()
        val timeState = rememberTimePickerState(
            initialHour = now.get(Calendar.HOUR_OF_DAY),
            initialMinute = now.get(Calendar.MINUTE),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { activeTimeTarget = null },
            title = { Text(if (activeTimeTarget == ActiveTimeTarget.TAKEN) "Taken / Ambil Time" else "Return / Kembali Time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply {
                            set(Calendar.HOUR_OF_DAY, timeState.hour)
                            set(Calendar.MINUTE, timeState.minute)
                        }
                        val formatted = SimpleDateFormat("hh:mm a", Locale.US).format(cal.time)
                        if (activeTimeTarget == ActiveTimeTarget.TAKEN) {
                            takenTime = formatted
                        } else {
                            returnTime = formatted
                        }
                        activeTimeTarget = null
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { activeTimeTarget = null }) { Text("Cancel") }
            }
        )
    }

    if (activeSignTarget != null) {
        val target = activeSignTarget!!
        SignaturePadDialog(
            title = if (target == ActiveSignTarget.HIRER) {
                stringResource(R.string.hirer_signature_label)
            } else {
                stringResource(R.string.authorised_signature_label)
            },
            initialEncoded = if (target == ActiveSignTarget.HIRER) hirerSignature else authorisedSignature,
            onDismiss = { activeSignTarget = null },
            onConfirm = { encoded ->
                if (target == ActiveSignTarget.HIRER) hirerSignature = encoded
                else authorisedSignature = encoded
                activeSignTarget = null
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) stringResource(R.string.edit_agreement) else stringResource(R.string.new_agreement),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Serial & Year Header Card
                FormSectionCard(title = "Memorandum Header • No. Siri") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = serialNumber,
                            onValueChange = { serialNumber = it.take(40) },
                            label = { Text("NO. Siri *") },
                            prefix = { Text("NO. ", fontFamily = MonoFontFamily) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("serial_input")
                        )
                        OutlinedTextField(
                            value = yearText,
                            onValueChange = { yearText = it.take(10) },
                            label = { Text("Tahun / Year *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 2. Hirer Details
                FormSectionCard(title = "Maklumat Penyewa • Hirer Details") {
                    OutlinedTextField(
                        value = hirerName,
                        onValueChange = { hirerName = it.take(120) },
                        label = { Text("Name / Nama *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hirer_name_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = icOrPassportNo,
                            onValueChange = { icOrPassportNo = it.take(60) },
                            label = { Text("I/C / Passport No. *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ic_input")
                        )
                        OutlinedTextField(
                            value = telephoneNo,
                            onValueChange = { telephoneNo = it.take(40) },
                            label = { Text("Telephone No. *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("phone_input")
                        )
                    }
                    OutlinedTextField(
                        value = hirerAddress,
                        onValueChange = { hirerAddress = it.take(300) },
                        label = { Text("Address / Alamat") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = drivingLicenseNo,
                            onValueChange = { drivingLicenseNo = it.take(60) },
                            label = { Text("Driving License / No. Lesen") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = licenseClass,
                            onValueChange = { licenseClass = it.take(30) },
                            label = { Text("Class / Kelas") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("D", "DA", "B2", "B", "GDL", "IDP").forEach { cls ->
                            FilterChip(
                                selected = licenseClass.equals(cls, ignoreCase = true),
                                onClick = { licenseClass = cls },
                                label = { Text(cls) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = hotelName,
                            onValueChange = { hotelName = it.take(120) },
                            label = { Text("Hotel / Penginapan") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = roomNo,
                            onValueChange = { roomNo = it.take(40) },
                            label = { Text("Room / No. Bilik") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                }

                // 3. Vehicle & Charges
                FormSectionCard(title = "Kenderaan & Bayaran • Vehicle & Pricing") {
                    Text(
                        text = "Type of Vehicle / Jenis Kenderaan",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VehicleCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = vehicleCategory == cat,
                                onClick = { vehicleCategory = cat },
                                leadingIcon = {
                                    Icon(
                                        imageVector = vehicleCategoryIcon(cat),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = { Text("${cat.labelEn} / ${cat.labelMs}") },
                                modifier = Modifier.testTag("category_chip_${cat.name.lowercase()}")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Clause 5 Excess: ${formatRm(vehicleCategory.excessClauseRm)} • Clause 6 Late Fee: ${formatRm(vehicleCategory.lateFeePerHourRm)}/hr",
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = vehicleModel,
                            onValueChange = { vehicleModel = it.take(100) },
                            label = { Text("Vehicle Model (e.g. Myvi 1.5)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = registrationNo,
                            onValueChange = { registrationNo = it.uppercase().take(30) },
                            label = { Text("Reg. No. / No. Kereta *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reg_no_input")
                        )
                    }

                    // Days Stepper + Daily Rate
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = { if (days > 1L) days -= 1L },
                                    modifier = Modifier.testTag("days_minus_button")
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease days")
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$days",
                                        fontFamily = MonoFontFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Hari / Days",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { if (days < 365L) days += 1L },
                                    modifier = Modifier.testTag("days_plus_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase days")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = dailyRateText,
                            onValueChange = { dailyRateText = it },
                            label = { Text("Rate / Day (RM)") },
                            prefix = { Text("RM ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("daily_rate_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = depositText,
                            onValueChange = { depositText = it },
                            label = { Text("Deposit / Cagaran (RM)") },
                            prefix = { Text("RM ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("deposit_input")
                        )
                        OutlinedTextField(
                            value = totalOverrideText,
                            onValueChange = {
                                autoCalculateTotal = false
                                totalOverrideText = it
                            },
                            label = { Text("Total / Jumlah (RM)") },
                            prefix = { Text("RM ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("total_input")
                        )
                    }
                    if (!autoCalculateTotal) {
                        TextButton(
                            onClick = { autoCalculateTotal = true }
                        ) {
                            Text("Re-sync Total with Days × Rate")
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(1000) },
                        label = { Text("Notes / Nota (Fuel, accessories, remarks)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 4. Rental Schedule
                FormSectionCard(title = "Tempoh Sewaan • Rental Schedule") {
                    Text(
                        text = "Taken / Ambil *",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { activeDateTarget = ActiveDateTarget.TAKEN },
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(takenDate)
                        }
                        OutlinedButton(
                            onClick = { activeTimeTarget = ActiveTimeTarget.TAKEN },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(takenTime.ifBlank { "Time" })
                        }
                    }

                    Text(
                        text = "Return / Kembali",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { activeDateTarget = ActiveDateTarget.RETURN },
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(returnDate.ifBlank { "Set Date" })
                        }
                        OutlinedButton(
                            onClick = { activeTimeTarget = ActiveTimeTarget.RETURN },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(returnTime.ifBlank { "Time" })
                        }
                    }
                }

                // 5. Terms & Conditions Acknowledgement
                FormSectionCard(title = "Syarat-syarat / Terms & Conditions (1–8)") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTermsExpanded = !showTermsExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showTermsExpanded) "Hide all 8 bilingual clauses" else "Review all 8 bilingual clauses",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Icon(
                            imageVector = if (showTermsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle Terms"
                        )
                    }

                    AnimatedVisibility(visible = showTermsExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider()
                            RentalTerms.clauses.forEach { clause ->
                                Text(
                                    text = "${clause.number}. ${clause.textMs}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = clause.textEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { termsAccepted = !termsAccepted },
                        verticalAlignment = Alignment.Top
                    ) {
                        Checkbox(
                            checked = termsAccepted,
                            onCheckedChange = { termsAccepted = it },
                            modifier = Modifier.testTag("terms_checkbox")
                        )
                        Text(
                            text = stringResource(R.string.terms_acknowledge_text),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }

                // 6. Dual Signatures
                FormSectionCard(title = "Tandatangan • Digital Signatures") {
                    SignaturePreviewBox(
                        label = stringResource(R.string.hirer_signature_label),
                        encodedSignature = hirerSignature,
                        editable = true,
                        testTag = "hirer_signature_box",
                        onRequestSign = { activeSignTarget = ActiveSignTarget.HIRER }
                    )

                    OutlinedTextField(
                        value = authorisedName,
                        onValueChange = { authorisedName = it.take(120) },
                        label = { Text("Authorised Officer Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    SignaturePreviewBox(
                        label = stringResource(R.string.authorised_signature_label),
                        encodedSignature = authorisedSignature,
                        editable = true,
                        testTag = "authorised_signature_box",
                        onRequestSign = { activeSignTarget = ActiveSignTarget.AUTHORISED }
                    )
                }

                if (validationError != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError ?: "",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        val err = when {
                            serialNumber.isBlank() -> "Serial No. is required."
                            hirerName.isBlank() -> "Name / Nama is required."
                            icOrPassportNo.isBlank() -> "I/C or Passport No. is required."
                            telephoneNo.isBlank() -> "Telephone No. is required."
                            registrationNo.isBlank() -> "Vehicle Reg. No. / No. Kereta is required."
                            yearText.trim().length < 2 -> "Year / Tahun is required."
                            else -> null
                        }
                        if (err != null) {
                            validationError = err
                            return@Button
                        }
                        validationError = null
                        val rate = dailyRateText.toDoubleOrNull() ?: 0.0
                        val deposit = depositText.toDoubleOrNull() ?: 0.0
                        val total = totalOverrideText.toDoubleOrNull() ?: (days * rate)

                        val agreement = RentalAgreement(
                            id = existing?.id ?: "",
                            userId = existing?.userId ?: "",
                            serialNumber = serialNumber.trim(),
                            status = existing?.status ?: AgreementStatus.ACTIVE.name,
                            hirerName = hirerName.trim(),
                            hirerAddress = hirerAddress.trim(),
                            icOrPassportNo = icOrPassportNo.trim(),
                            telephoneNo = telephoneNo.trim(),
                            drivingLicenseNo = drivingLicenseNo.trim(),
                            licenseClass = licenseClass.trim(),
                            hotelName = hotelName.trim(),
                            roomNo = roomNo.trim(),
                            yearText = yearText.trim(),
                            takenDate = takenDate.trim(),
                            takenTime = takenTime.trim(),
                            returnDate = returnDate.trim(),
                            returnTime = returnTime.trim(),
                            days = days,
                            vehicleCategory = vehicleCategory.name,
                            vehicleModel = vehicleModel.trim(),
                            registrationNo = registrationNo.trim().uppercase(),
                            dailyRateRm = rate,
                            depositRm = deposit,
                            totalRm = total,
                            lateHours = existing?.lateHours ?: 0L,
                            lateFeeRm = existing?.lateFeeRm ?: 0.0,
                            notes = notes.trim(),
                            termsAccepted = termsAccepted,
                            hirerSignature = hirerSignature,
                            authorisedSignature = authorisedSignature,
                            authorisedName = authorisedName.trim()
                        )
                        viewModel.saveAgreement(
                            existingId = existing?.id,
                            agreement = agreement,
                            onSaved = onSaved
                        )
                    },
                    enabled = !mutationBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_memo_button")
                ) {
                    if (mutationBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Saving…")
                    } else {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.save_agreement))
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            content()
        }
    }
}
