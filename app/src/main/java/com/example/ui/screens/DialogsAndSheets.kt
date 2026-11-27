package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.calculator.CalculatorEngine
import com.example.data.db.CustomerEntity
import com.example.data.db.LedgerTransactionEntity
import com.example.data.db.TransactionType
import com.example.ui.SmsPreviewRequest
import com.example.ui.components.MonoChip
import com.example.ui.components.MonoOutlinedButton
import com.example.ui.components.MonoPrimaryButton
import com.example.ui.components.MonoTextField
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoCanvas
import com.example.ui.theme.MonoCharcoal
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoSlate
import com.example.ui.theme.MonoSoftGrey
import com.example.ui.theme.MonoWhite

@Composable
fun CustomerFormDialog(
    initialCustomer: CustomerEntity? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, address: String, openingBalance: Double, smsConsent: Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initialCustomer?.name ?: "") }
    var phone by remember { mutableStateOf(initialCustomer?.phone ?: "") }
    var address by remember { mutableStateOf(initialCustomer?.address ?: "") }
    var opening by remember {
        mutableStateOf(
            if (initialCustomer == null || initialCustomer.openingBalance == 0.0) ""
            else initialCustomer.openingBalance.toString()
        )
    }
    var smsConsent by remember { mutableStateOf(initialCustomer?.smsConsent ?: true) }
    var errorMsg by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoWhite,
        title = {
            Text(
                text = if (initialCustomer == null) strings.addCustomer else strings.editCustomer,
                style = MaterialTheme.typography.titleLarge,
                color = MonoBlack
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonoTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = "" },
                    label = strings.customerName,
                    modifier = Modifier.testTag("customer_name_input")
                )
                MonoTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = "" },
                    label = strings.mobileNumber,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.testTag("customer_phone_input")
                )
                MonoTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = strings.addressOptional
                )
                MonoTextField(
                    value = opening,
                    onValueChange = { opening = it },
                    label = strings.openingBalance,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    placeholder = "0"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { smsConsent = !smsConsent }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = smsConsent,
                        onCheckedChange = { smsConsent = it },
                        colors = CheckboxDefaults.colors(checkedColor = MonoBlack, checkmarkColor = MonoWhite)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.smsConsentLabel, style = MaterialTheme.typography.bodyMedium, color = MonoBlack)
                }
                if (errorMsg.isNotEmpty()) {
                    Text(errorMsg, style = MaterialTheme.typography.labelMedium, color = MonoBlack)
                }
            }
        },
        confirmButton = {
            MonoPrimaryButton(
                text = strings.save,
                onClick = {
                    val cleanName = name.trim()
                    val cleanPhone = phone.trim().replace(Regex("[\\s()-]"), "")
                    if (cleanName.isEmpty()) {
                        errorMsg = "Please enter customer name"
                        return@MonoPrimaryButton
                    }
                    if (cleanPhone.length < 7) {
                        errorMsg = "Please enter valid mobile number"
                        return@MonoPrimaryButton
                    }
                    val ob = opening.toDoubleOrNull() ?: 0.0
                    onSave(cleanName, cleanPhone, address.trim(), ob, smsConsent)
                },
                modifier = Modifier.testTag("save_customer_btn")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = MonoSlate)
            }
        }
    )
}

@Composable
fun TransactionFormDialog(
    initialType: TransactionType,
    existingTransaction: LedgerTransactionEntity? = null,
    onDismiss: () -> Unit,
    onSave: (type: TransactionType, amount: Double, notes: String, invoiceNo: String, productName: String, timestamp: Long) -> Unit
) {
    val strings = LocalAppStrings.current
    var type by remember {
        mutableStateOf(
            existingTransaction?.let { TransactionType.fromId(it.type) } ?: initialType
        )
    }
    var amountText by remember {
        mutableStateOf(existingTransaction?.amount?.toString() ?: "")
    }
    var notes by remember { mutableStateOf(existingTransaction?.notes ?: "") }
    var invoiceNo by remember { mutableStateOf(existingTransaction?.invoiceNumber ?: "") }
    var productName by remember { mutableStateOf(existingTransaction?.productName ?: "") }
    var errorMsg by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoWhite,
        title = {
            Text(
                text = if (existingTransaction == null) {
                    if (type == TransactionType.UDHAAR) "${strings.udhaar} (+)" else "${strings.jama} (−)"
                } else {
                    if (strings.isHindi) "लेन-देन संपादित करें" else "Edit Transaction"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MonoBlack
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonoChip(
                        text = strings.udhaar,
                        selected = type == TransactionType.UDHAAR,
                        onClick = { type = TransactionType.UDHAAR }
                    )
                    MonoChip(
                        text = strings.jama,
                        selected = type == TransactionType.JAMA,
                        onClick = { type = TransactionType.JAMA }
                    )
                }
                MonoTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMsg = "" },
                    label = strings.amount,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.testTag("tx_amount_input")
                )
                MonoTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = strings.notes
                )
                MonoTextField(
                    value = invoiceNo,
                    onValueChange = { invoiceNo = it },
                    label = strings.invoiceNo
                )
                MonoTextField(
                    value = productName,
                    onValueChange = { productName = it },
                    label = strings.productName
                )
                if (errorMsg.isNotEmpty()) {
                    Text(errorMsg, style = MaterialTheme.typography.labelMedium, color = MonoBlack)
                }
            }
        },
        confirmButton = {
            MonoPrimaryButton(
                text = strings.save,
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        errorMsg = "Enter a valid amount > 0"
                        return@MonoPrimaryButton
                    }
                    onSave(
                        type,
                        amt,
                        notes.trim(),
                        invoiceNo.trim(),
                        productName.trim(),
                        existingTransaction?.timestamp ?: System.currentTimeMillis()
                    )
                },
                modifier = Modifier.testTag("save_tx_btn")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = MonoSlate)
            }
        }
    )
}

@Composable
fun PostToKhataDialog(
    customers: List<CustomerEntity>,
    defaultAmount: Double,
    defaultNote: String,
    onDismiss: () -> Unit,
    onConfirm: (customerId: Long, type: TransactionType, amount: Double, note: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedCustomerId by remember { mutableStateOf(customers.firstOrNull()?.id) }
    var type by remember { mutableStateOf(TransactionType.UDHAAR) }
    var amountText by remember {
        mutableStateOf(if (defaultAmount > 0.0) String.format(java.util.Locale.US, "%.2f", defaultAmount) else "")
    }
    var noteText by remember { mutableStateOf(defaultNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoWhite,
        title = {
            Text(strings.addToLedger, style = MaterialTheme.typography.titleLarge, color = MonoBlack)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (customers.isEmpty()) {
                    Text(strings.noCustomersBody, style = MaterialTheme.typography.bodyMedium, color = MonoSlate)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonoChip(
                            text = strings.udhaar,
                            selected = type == TransactionType.UDHAAR,
                            onClick = { type = TransactionType.UDHAAR }
                        )
                        MonoChip(
                            text = strings.jama,
                            selected = type == TransactionType.JAMA,
                            onClick = { type = TransactionType.JAMA }
                        )
                    }
                    MonoTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = strings.amount,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    MonoTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = strings.notes
                    )
                    Text(
                        text = if (strings.isHindi) "ग्राहक चुनें" else "Select Customer",
                        style = MaterialTheme.typography.labelLarge,
                        color = MonoSlate
                    )
                    LazyColumn(modifier = Modifier.height(150.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(customers, key = { it.id }) { cust ->
                            val selected = selectedCustomerId == cust.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedCustomerId = cust.id },
                                color = if (selected) MonoBlack else MonoSoftGrey,
                                border = BorderStroke(1.dp, if (selected) MonoBlack else MonoBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(cust.name, color = if (selected) MonoWhite else MonoBlack, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        CalculatorEngine.formatInr(cust.currentBalance),
                                        color = if (selected) MonoSoftGrey else MonoSlate,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (customers.isNotEmpty()) {
                MonoPrimaryButton(
                    text = strings.save,
                    onClick = {
                        val cid = selectedCustomerId ?: return@MonoPrimaryButton
                        val amt = amountText.toDoubleOrNull() ?: return@MonoPrimaryButton
                        if (amt > 0.0) {
                            onConfirm(cid, type, amt, noteText)
                        }
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = MonoSlate)
            }
        }
    )
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoWhite,
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = MonoBlack) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium, color = MonoSlate) },
        confirmButton = {
            MonoPrimaryButton(
                text = strings.delete,
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_delete_btn")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = MonoSlate)
            }
        }
    )
}

@Composable
fun SmsPreviewDialog(
    request: SmsPreviewRequest,
    hasDirectPermission: Boolean,
    onDismiss: () -> Unit,
    onSendViaMessagesApp: (String) -> Unit,
    onSendDirect: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var editableMessage by remember(request) { mutableStateOf(request.messageBody) }
    var pendingDirectAfterGrant by remember { mutableStateOf(false) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingDirectAfterGrant) {
            pendingDirectAfterGrant = false
            onSendDirect(editableMessage)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoWhite,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Sms, contentDescription = null, tint = MonoBlack)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (strings.isHindi) "SMS पूर्वावलोकन" else "SMS Preview",
                    style = MaterialTheme.typography.titleLarge,
                    color = MonoBlack
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${request.customer.name} (${request.customer.phone})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MonoBlack
                )
                Surface(
                    color = MonoSoftGrey,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MonoBorder)
                ) {
                    Text(
                        text = if (request.customer.smsConsent) {
                            if (strings.isHindi) "ग्राहक SMS सहमति: चालू (Consent ON)" else "Customer SMS Consent: ON"
                        } else {
                            if (strings.isHindi) "चेतावनी: ग्राहक SMS सहमति बंद है" else "Warning: Customer SMS Consent is OFF"
                        },
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MonoBlack
                    )
                }

                MonoTextField(
                    value = editableMessage,
                    onValueChange = { editableMessage = it },
                    label = if (strings.isHindi) "SMS संदेश" else "SMS Message",
                    singleLine = false
                )

                MonoPrimaryButton(
                    text = if (strings.isHindi) "Messages ऐप से भेजें (सुरक्षित)" else "Send via Messages App",
                    icon = Icons.AutoMirrored.Filled.Send,
                    onClick = { onSendViaMessagesApp(editableMessage) },
                    modifier = Modifier.fillMaxWidth()
                )

                if (request.customer.smsConsent) {
                    MonoOutlinedButton(
                        text = if (hasDirectPermission) {
                            if (strings.isHindi) "सीधा SMS भेजें (Direct)" else "Send Directly (SmsManager)"
                        } else {
                            if (strings.isHindi) "अनुमति दें व सीधा भेजें" else "Grant Permission & Send Direct"
                        },
                        onClick = {
                            if (hasDirectPermission) {
                                onSendDirect(editableMessage)
                            } else {
                                pendingDirectAfterGrant = true
                                smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = MonoSlate)
            }
        }
    )
}

@Composable
fun ScheduleReminderDialog(
    customer: CustomerEntity,
    onDismiss: () -> Unit,
    onSchedule: (delayMinutes: Long, note: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedMinutes by remember { mutableStateOf(60L) }
    var customNote by remember { mutableStateOf("") }

    val options = listOf(
        15L to (if (strings.isHindi) "15 मिनट" else "15 Min"),
        60L to (if (strings.isHindi) "1 घंटा" else "1 Hour"),
        1440L to (if (strings.isHindi) "कल (24 घंटे)" else "Tomorrow"),
        4320L to (if (strings.isHindi) "3 दिन बाद" else "3 Days"),
        10080L to (if (strings.isHindi) "7 दिन बाद" else "7 Days")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoWhite,
        title = { Text(strings.scheduleReminder, style = MaterialTheme.typography.titleLarge, color = MonoBlack) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${customer.name} • Baaki ${CalculatorEngine.formatInr(customer.currentBalance)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MonoSlate
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.take(3).forEach { (mins, label) ->
                        MonoChip(
                            text = label,
                            selected = selectedMinutes == mins,
                            onClick = { selectedMinutes = mins }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.drop(3).forEach { (mins, label) ->
                        MonoChip(
                            text = label,
                            selected = selectedMinutes == mins,
                            onClick = { selectedMinutes = mins }
                        )
                    }
                }
                MonoTextField(
                    value = customNote,
                    onValueChange = { customNote = it },
                    label = strings.notes
                )
            }
        },
        confirmButton = {
            MonoPrimaryButton(
                text = strings.scheduleReminder,
                onClick = { onSchedule(selectedMinutes, customNote) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = MonoSlate)
            }
        }
    )
}

@Composable
fun PinLockOverlayScreen(
    onVerifyPin: (String) -> Boolean
) {
    val strings = LocalAppStrings.current
    var pin by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MonoCanvas)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MonoBlack),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = MonoWhite, modifier = Modifier.size(30.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(strings.appTitle, style = MaterialTheme.typography.headlineMedium, color = MonoBlack)
        Spacer(modifier = Modifier.height(4.dp))
        Text(strings.enterPin, style = MaterialTheme.typography.bodyMedium, color = MonoSlate)
        Spacer(modifier = Modifier.height(20.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(4) { idx ->
                val filled = idx < pin.length
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (filled) MonoBlack else MonoBorder)
                )
            }
        }

        if (showError) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(strings.wrongPin, style = MaterialTheme.typography.labelLarge, color = MonoBlack)
        }

        Spacer(modifier = Modifier.height(28.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("CLR", "0", "DEL")
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    row.forEach { key ->
                        Surface(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable {
                                    showError = false
                                    when (key) {
                                        "CLR" -> pin = ""
                                        "DEL" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                        else -> {
                                            if (pin.length < 4) {
                                                pin += key
                                                if (pin.length == 4) {
                                                    val ok = onVerifyPin(pin)
                                                    if (!ok) {
                                                        showError = true
                                                        pin = ""
                                                    }
                                                }
                                            }
                                        }
                                    }
                                },
                            shape = CircleShape,
                            color = if (key in listOf("CLR", "DEL")) MonoSoftGrey else MonoWhite,
                            border = BorderStroke(1.dp, MonoBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "DEL") {
                                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", tint = MonoBlack)
                                } else {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MonoBlack
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
