package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AgreementStatus
import com.example.data.RentalAgreement
import com.example.data.RentalTerms
import com.example.data.formatRm
import com.example.print.RentalMemorandumPrinter
import com.example.ui.AgreementsViewModel
import com.example.ui.UiState
import com.example.ui.components.LicensePlateBadge
import com.example.ui.components.SignaturePreviewBox
import com.example.ui.components.StatusPill
import com.example.ui.components.VehicleCategoryRowBadge
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgreementDetailScreen(
    viewModel: AgreementsViewModel,
    agreementId: String,
    onBack: () -> Unit,
    onEdit: (String) -> Unit
) {
    val context = LocalContext.current
    val agreementsState by viewModel.agreementsState.collectAsStateWithLifecycle()
    val mutationBusy by viewModel.mutationBusy.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val agreement = remember(agreementsState, agreementId) {
        (agreementsState as? UiState.Success)?.data?.firstOrNull { it.id == agreementId }
    }

    var showReturnDialog by remember { mutableStateOf(false) }
    var showVoidDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showClauses by remember { mutableStateOf(false) }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    if (agreement != null && showReturnDialog) {
        ReturnCheckoutDialog(
            agreement = agreement,
            busy = mutationBusy,
            onDismiss = { showReturnDialog = false },
            onConfirm = { rDate, rTime, lateHrs, lateFee, finalTotal, notes ->
                viewModel.completeReturn(
                    agreement = agreement,
                    returnDate = rDate,
                    returnTime = rTime,
                    days = agreement.days,
                    lateHours = lateHrs,
                    lateFeeRm = lateFee,
                    totalRm = finalTotal,
                    notes = notes,
                    onCompleted = { showReturnDialog = false }
                )
            }
        )
    }

    if (agreement != null && showVoidDialog) {
        var voidReason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showVoidDialog = false },
            title = { Text("Void Memo #${agreement.serialNumber}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Voiding locks this memorandum permanently as VOID.")
                    OutlinedTextField(
                        value = voidReason,
                        onValueChange = { voidReason = it.take(200) },
                        label = { Text("Reason (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.voidAgreement(agreement, voidReason) {
                            showVoidDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Void Memo") }
            },
            dismissButton = {
                TextButton(onClick = { showVoidDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (agreement != null && showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Memo #${agreement.serialNumber}?") },
            text = { Text("This permanently deletes the memorandum record from your ledger.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAgreement(agreement.id, agreement.serialNumber) {
                            showDeleteDialog = false
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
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
                        text = agreement?.let { "MEMO NO. ${it.serialNumber}" } ?: "Memorandum",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (agreement != null) {
                        if (agreement.statusEnum() == AgreementStatus.ACTIVE) {
                            IconButton(
                                onClick = { onEdit(agreement.id) },
                                modifier = Modifier.testTag("edit_memo_button")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit")
                            }
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("delete_memo_button")
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (agreement == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                if (agreementsState is UiState.Loading) {
                    CircularProgressIndicator()
                } else {
                    Text("Memorandum not found.", style = MaterialTheme.typography.bodyLarge)
                }
            }
            return@Scaffold
        }

        val category = agreement.categoryEnum()
        val status = agreement.statusEnum()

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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Action Row: Print PDF & Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { RentalMemorandumPrinter.printAgreement(context, agreement) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("print_pdf_button")
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.print_pdf))
                    }
                    OutlinedButton(
                        onClick = { shareAgreementSummary(context, agreement) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.8f)
                            .height(48.dp)
                            .testTag("share_memo_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.share_summary))
                    }
                }

                // Official Header Card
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.memo_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "NO. ${agreement.serialNumber}  •  Year ${agreement.yearText}",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            StatusPill(status = status)
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                VehicleCategoryRowBadge(category = category)
                                if (agreement.vehicleModel.isNotBlank()) {
                                    Text(
                                        text = agreement.vehicleModel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            LicensePlateBadge(regNo = agreement.registrationNo)
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DetailRow("Taken / Ambil", "${agreement.takenDate} ${agreement.takenTime}".trim())
                                DetailRow("Return / Kembali", "${agreement.returnDate.ifBlank { "-" }} ${agreement.returnTime}".trim())
                                DetailRow("Duration / Hari", "${agreement.days} Day(s)")
                            }
                        }
                    }
                }

                // Hirer Details Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Maklumat Penyewa • Hirer Information",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        DetailRow("Name / Nama", agreement.hirerName)
                        DetailRow("I/C / Passport No.", agreement.icOrPassportNo)
                        DetailRow("Telephone No.", agreement.telephoneNo)
                        if (agreement.hirerAddress.isNotBlank()) {
                            DetailRow("Address / Alamat", agreement.hirerAddress)
                        }
                        if (agreement.drivingLicenseNo.isNotBlank() || agreement.licenseClass.isNotBlank()) {
                            DetailRow(
                                "License / Kelas",
                                "${agreement.drivingLicenseNo.ifBlank { "-" }} (Class ${agreement.licenseClass.ifBlank { "-" }})"
                            )
                        }
                        if (agreement.hotelName.isNotBlank() || agreement.roomNo.isNotBlank()) {
                            DetailRow(
                                "Hotel / Room",
                                "${agreement.hotelName.ifBlank { "-" }} • Room ${agreement.roomNo.ifBlank { "-" }}"
                            )
                        }
                    }
                }

                // Financial Breakdown Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Bayaran & Cagaran • Payment & Deposit",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        DetailRow("Daily Rate × ${agreement.days}d", formatRm(agreement.dailyRateRm), mono = true)
                        DetailRow("Deposit / Cagaran", formatRm(agreement.depositRm), mono = true)
                        if (agreement.lateHours > 0 || agreement.lateFeeRm > 0.0) {
                            DetailRow(
                                "Late Surcharge (${agreement.lateHours}h)",
                                formatRm(agreement.lateFeeRm),
                                mono = true
                            )
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total / Jumlah",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formatRm(agreement.totalRm),
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Insurance Excess Clause: ${formatRm(category.excessClauseRm)} • Late Rate: ${formatRm(category.lateFeePerHourRm)}/hr",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (agreement.notes.isNotBlank()) {
                            HorizontalDivider()
                            DetailRow("Notes / Nota", agreement.notes)
                        }
                    }
                }

                // Terms & Signatures Card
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = if (agreement.termsAccepted) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (agreement.termsAccepted) "8 Terms Accepted" else "Terms Pending",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            TextButton(onClick = { showClauses = !showClauses }) {
                                Text(if (showClauses) "Hide" else "View Clauses")
                                Icon(
                                    imageVector = if (showClauses) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null
                                )
                            }
                        }

                        AnimatedVisibility(visible = showClauses) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                HorizontalDivider()
                                RentalTerms.clauses.forEach { c ->
                                    Text(
                                        text = "${c.number}. ${c.textMs} / ${c.textEn}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        SignaturePreviewBox(
                            label = stringResource(R.string.hirer_signature_label),
                            encodedSignature = agreement.hirerSignature,
                            editable = false
                        )
                        SignaturePreviewBox(
                            label = "${stringResource(R.string.authorised_signature_label)} (${agreement.authorisedName.ifBlank { "Staff" }})",
                            encodedSignature = agreement.authorisedSignature,
                            editable = false
                        )
                    }
                }

                // Lifecycle Actions for ACTIVE agreements
                if (status == AgreementStatus.ACTIVE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showVoidDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("void_memo_button")
                        ) {
                            Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.void_agreement))
                        }

                        Button(
                            onClick = { showReturnDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(50.dp)
                                .testTag("complete_return_button")
                        ) {
                            Icon(Icons.Filled.AssignmentTurnedIn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.complete_return))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            fontFamily = if (mono) MonoFontFamily else null,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
private fun ReturnCheckoutDialog(
    agreement: RentalAgreement,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Long, Double, Double, String) -> Unit
) {
    val category = agreement.categoryEnum()
    val today = remember { SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date()) }
    val nowTime = remember { SimpleDateFormat("hh:mm a", Locale.US).format(Date()) }

    var returnDate by remember { mutableStateOf(agreement.returnDate.ifBlank { today }) }
    var returnTime by remember { mutableStateOf(agreement.returnTime.ifBlank { nowTime }) }
    var lateHoursText by remember { mutableStateOf(agreement.lateHours.toString()) }
    var notes by remember { mutableStateOf(agreement.notes) }

    val lateHours = (lateHoursText.toLongOrNull() ?: 0L).coerceIn(0L, 10000L)
    val lateFee = lateHours * category.lateFeePerHourRm
    val baseTotal = agreement.days * agreement.dailyRateRm
    val updatedTotal = if (agreement.totalRm > baseTotal) agreement.totalRm + lateFee else baseTotal + lateFee
    val depositBalance = agreement.depositRm - lateFee

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Complete Vehicle Return") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Clause 6 Late Rate for ${category.labelEn}: ${formatRm(category.lateFeePerHourRm)}/hr",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = returnDate,
                        onValueChange = { returnDate = it.take(40) },
                        label = { Text("Return Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = returnTime,
                        onValueChange = { returnTime = it.take(20) },
                        label = { Text("Time") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = lateHoursText,
                    onValueChange = { lateHoursText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Late Return Hours (0 if on time)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("late_hours_input")
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DetailRow("Late Surcharge", formatRm(lateFee), mono = true)
                        DetailRow("Final Total RM", formatRm(updatedTotal), mono = true)
                        DetailRow(
                            if (depositBalance >= 0) "Refundable Deposit" else "Balance Due",
                            formatRm(kotlin.math.abs(depositBalance)),
                            mono = true
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(1000) },
                    label = { Text("Return Condition Notes") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(returnDate, returnTime, lateHours, lateFee, updatedTotal, notes) },
                enabled = !busy,
                modifier = Modifier.testTag("confirm_return_button")
            ) {
                Text(if (busy) "Saving…" else "Confirm Return")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun shareAgreementSummary(context: android.content.Context, a: RentalAgreement) {
    val summary = buildString {
        appendLine("MEMORANDUM FOR RENTAL AGREEMENT")
        appendLine("NO. ${a.serialNumber} (${a.status})")
        appendLine("Hirer: ${a.hirerName} | ${a.icOrPassportNo}")
        appendLine("Tel: ${a.telephoneNo}")
        appendLine("Vehicle: ${a.categoryEnum().labelEn} ${a.vehicleModel} (${a.registrationNo})")
        appendLine("Taken: ${a.takenDate} ${a.takenTime}".trim())
        appendLine("Return: ${a.returnDate.ifBlank { "-" }} ${a.returnTime}".trim())
        appendLine("Days: ${a.days} | Rate: ${formatRm(a.dailyRateRm)}/day")
        appendLine("Deposit: ${formatRm(a.depositRm)}")
        if (a.lateFeeRm > 0) appendLine("Late Surcharge (${a.lateHours}h): ${formatRm(a.lateFeeRm)}")
        appendLine("Total: ${formatRm(a.totalRm)}")
        appendLine("Terms 1-8 Acknowledged: ${if (a.termsAccepted) "Yes" else "Pending"}")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Rental Agreement NO. ${a.serialNumber}")
        putExtra(Intent.EXTRA_TEXT, summary)
    }
    context.startActivity(Intent.createChooser(intent, "Share Rental Memorandum"))
}
