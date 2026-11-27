package com.example.ui.screens

import android.Manifest
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.CustomUnitEntity
import com.example.data.db.SmsSendMode
import com.example.data.db.UnitCategory
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.UserPreferences
import com.example.ui.components.MonoChip
import com.example.ui.components.MonoOutlinedButton
import com.example.ui.components.MonoPrimaryButton
import com.example.ui.components.MonoTextField
import com.example.ui.components.MonochromeCard
import com.example.ui.components.MonochromeTopBar
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoCanvas
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MonoSlate
import com.example.ui.theme.MonoSoftGrey
import com.example.ui.theme.MonoWhite

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    hasSendSmsPermission: Boolean,
    onUpdateProfile: (ownerName: String, businessName: String) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onUpdateSmsSettings: (
        autoSmsEnabled: Boolean,
        sendMode: SmsSendMode,
        onNewUdhaar: Boolean,
        onPaymentReceived: Boolean,
        onBalanceUpdate: Boolean,
        signature: String
    ) -> Unit,
    onSetPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onOpenCustomUnits: () -> Unit,
    onExportBackupToUri: (Uri) -> Unit,
    onShareBackupFile: () -> Unit,
    onRestoreBackupFromUri: (Uri) -> Unit
) {
    val strings = LocalAppStrings.current

    var ownerName by remember(preferences.ownerName) { mutableStateOf(preferences.ownerName) }
    var businessName by remember(preferences.businessName) { mutableStateOf(preferences.businessName) }
    var smsSignature by remember(preferences.smsSignature) { mutableStateOf(preferences.smsSignature) }
    var smsPermissionGranted by remember { mutableStateOf(hasSendSmsPermission) }

    var showPinDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val smsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        smsPermissionGranted = granted
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackupToUri(uri)
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreBackupFromUri(uri)
    }

    Column(modifier = Modifier.fillMaxSize().background(MonoCanvas)) {
        MonochromeTopBar(
            title = strings.navSettings,
            subtitle = "${preferences.businessName} • ${preferences.ownerName}"
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Owner & Business Profile
            item {
                MonochromeCard {
                    Text(strings.ownerProfile, style = MaterialTheme.typography.titleMedium, color = MonoBlack)
                    Spacer(modifier = Modifier.height(10.dp))
                    MonoTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = strings.ownerName
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MonoTextField(
                        value = businessName,
                        onValueChange = { businessName = it },
                        label = strings.businessName
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(strings.currencyLabel, style = MaterialTheme.typography.labelLarge, color = MonoSlate)
                    Spacer(modifier = Modifier.height(10.dp))
                    MonoPrimaryButton(
                        text = strings.save,
                        onClick = { onUpdateProfile(ownerName, businessName) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Language
            item {
                MonochromeCard {
                    Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = MonoBlack)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MonoChip(
                            text = "English",
                            selected = preferences.language == AppLanguage.ENGLISH,
                            onClick = { onSetLanguage(AppLanguage.ENGLISH) }
                        )
                        MonoChip(
                            text = "हिंदी (Hindi)",
                            selected = preferences.language == AppLanguage.HINDI,
                            onClick = { onSetLanguage(AppLanguage.HINDI) }
                        )
                    }
                }
            }

            // Automatic SMS Settings
            item {
                MonochromeCard {
                    Text(strings.smsSettings, style = MaterialTheme.typography.titleMedium, color = MonoBlack)
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingSwitchRow(
                        label = if (strings.isHindi) "ऑटोमैटिक SMS अलर्ट चालू करें" else "Enable Automatic SMS Alerts",
                        checked = preferences.autoSmsEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSmsSettings(
                                enabled,
                                preferences.smsSendMode,
                                preferences.smsOnNewUdhaar,
                                preferences.smsOnPaymentReceived,
                                preferences.smsOnBalanceUpdate,
                                smsSignature
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonoChip(
                            text = if (strings.isHindi) "Messages ऐप (सुरक्षित)" else "Messages App (Play-Safe)",
                            selected = preferences.smsSendMode == SmsSendMode.INTENT_FALLBACK,
                            onClick = {
                                onUpdateSmsSettings(
                                    preferences.autoSmsEnabled,
                                    SmsSendMode.INTENT_FALLBACK,
                                    preferences.smsOnNewUdhaar,
                                    preferences.smsOnPaymentReceived,
                                    preferences.smsOnBalanceUpdate,
                                    smsSignature
                                )
                            }
                        )
                        MonoChip(
                            text = if (strings.isHindi) "सीधा SMS" else "Direct SmsManager",
                            selected = preferences.smsSendMode == SmsSendMode.DIRECT_SMS,
                            onClick = {
                                onUpdateSmsSettings(
                                    preferences.autoSmsEnabled,
                                    SmsSendMode.DIRECT_SMS,
                                    preferences.smsOnNewUdhaar,
                                    preferences.smsOnPaymentReceived,
                                    preferences.smsOnBalanceUpdate,
                                    smsSignature
                                )
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (!smsPermissionGranted) {
                        MonoOutlinedButton(
                            text = if (strings.isHindi) "SEND_SMS अनुमति दें" else "Grant SEND_SMS Permission",
                            onClick = { smsPermLauncher.launch(Manifest.permission.SEND_SMS) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = if (strings.isHindi) "SMS अनुमति: स्वीकृत ✓" else "Direct SMS Permission: Granted ✓",
                            style = MaterialTheme.typography.labelLarge,
                            color = MonoBlack
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MonoBorder)
                    SettingSwitchRow(
                        label = if (strings.isHindi) "नया उधार होने पर SMS" else "SMS on New Udhaar",
                        checked = preferences.smsOnNewUdhaar,
                        onCheckedChange = { v ->
                            onUpdateSmsSettings(
                                preferences.autoSmsEnabled, preferences.smsSendMode, v,
                                preferences.smsOnPaymentReceived, preferences.smsOnBalanceUpdate, smsSignature
                            )
                        }
                    )
                    SettingSwitchRow(
                        label = if (strings.isHindi) "जमा (Payment) मिलने पर SMS" else "SMS on Payment Received",
                        checked = preferences.smsOnPaymentReceived,
                        onCheckedChange = { v ->
                            onUpdateSmsSettings(
                                preferences.autoSmsEnabled, preferences.smsSendMode, preferences.smsOnNewUdhaar,
                                v, preferences.smsOnBalanceUpdate, smsSignature
                            )
                        }
                    )
                    SettingSwitchRow(
                        label = if (strings.isHindi) "बाक़ी बैलेंस अपडेट SMS" else "SMS on Balance Update",
                        checked = preferences.smsOnBalanceUpdate,
                        onCheckedChange = { v ->
                            onUpdateSmsSettings(
                                preferences.autoSmsEnabled, preferences.smsSendMode, preferences.smsOnNewUdhaar,
                                preferences.smsOnPaymentReceived, v, smsSignature
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MonoTextField(
                        value = smsSignature,
                        onValueChange = { smsSignature = it },
                        label = if (strings.isHindi) "SMS हस्ताक्षर (Signature)" else "SMS Signature"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MonoOutlinedButton(
                        text = strings.save,
                        onClick = {
                            onUpdateSmsSettings(
                                preferences.autoSmsEnabled,
                                preferences.smsSendMode,
                                preferences.smsOnNewUdhaar,
                                preferences.smsOnPaymentReceived,
                                preferences.smsOnBalanceUpdate,
                                smsSignature
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Custom Units Management
            item {
                MonochromeCard(onClick = onOpenCustomUnits) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Scale, contentDescription = null, tint = MonoBlack)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(strings.customUnits, style = MaterialTheme.typography.titleMedium, color = MonoBlack)
                                Text("KG, GM, MG, TON, L, ML, KL & Custom", style = MaterialTheme.typography.bodyMedium, color = MonoSlate)
                            }
                        }
                        Text("Manage →", style = MaterialTheme.typography.labelLarge, color = MonoBlack)
                    }
                }
            }

            // App Lock PIN
            item {
                MonochromeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = MonoBlack)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(strings.appLockPin, style = MaterialTheme.typography.titleMedium, color = MonoBlack)
                                Text(
                                    text = if (preferences.pinEnabled) "PIN Active" else "Optional 4-digit offline PIN",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MonoSlate
                                )
                            }
                        }
                        if (preferences.pinEnabled) {
                            MonoOutlinedButton(text = "Disable", onClick = onDisablePin)
                        } else {
                            MonoPrimaryButton(text = "Set PIN", onClick = { showPinDialog = true })
                        }
                    }
                }
            }

            // Backup & Restore
            item {
                MonochromeCard {
                    Text(strings.backupAndRestore, style = MaterialTheme.typography.titleMedium, color = MonoBlack)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (strings.isHindi) "100% ऑफ़लाइन लोकल Room डेटाबेस। बिना अनुमति कोई डेटा अपलोड नहीं होता।"
                        else "100% offline Room database. No forced Google login. Data stays private on your device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MonoSlate
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    MonoPrimaryButton(
                        text = strings.exportBackupJson,
                        icon = Icons.Filled.Backup,
                        onClick = { createBackupLauncher.launch("custom_hisab_backup.json") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonoOutlinedButton(
                            text = strings.restoreBackupJson,
                            icon = Icons.Filled.Restore,
                            onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        )
                        MonoOutlinedButton(
                            text = strings.shareStatement,
                            icon = Icons.Filled.Share,
                            onClick = onShareBackupFile,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // App Info & Privacy Policy
            item {
                MonochromeCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = MonoBlack)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("CUSTOM HISAB CALCULATOR", style = MaterialTheme.typography.titleMedium, color = MonoBlack)
                            Text("Owner: Hardik Kumar • v1.0.0 • Monochrome Edition", style = MaterialTheme.typography.bodyMedium, color = MonoSlate)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    MonoOutlinedButton(
                        text = strings.privacyPolicy,
                        icon = Icons.Filled.PrivacyTip,
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showPinDialog) {
        var newPin by remember { mutableStateOf("") }
        var pinErr by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = MonoWhite,
            title = { Text(strings.appLockPin, style = MaterialTheme.typography.titleLarge, color = MonoBlack) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonoTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) { newPin = it; pinErr = "" } },
                        label = strings.enterPin,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    if (pinErr.isNotEmpty()) {
                        Text(pinErr, style = MaterialTheme.typography.labelMedium, color = MonoBlack)
                    }
                }
            },
            confirmButton = {
                MonoPrimaryButton(
                    text = strings.save,
                    onClick = {
                        if (newPin.length == 4) {
                            onSetPin(newPin)
                            showPinDialog = false
                        } else {
                            pinErr = "Enter 4 digits"
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text(strings.cancel, color = MonoSlate) }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = MonoWhite,
            title = { Text(strings.privacyPolicy, style = MaterialTheme.typography.titleLarge, color = MonoBlack) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CUSTOM HISAB CALCULATOR (Owner: Hardik Kumar) is strictly offline-first.",
                        style = MaterialTheme.typography.titleMedium,
                        color = MonoBlack
                    )
                    Text(
                        text = "• All customer records, Udhaar/Jama entries, audit logs, and calculator history are stored locally in your device's Room SQLite database.\n" +
                            "• No compulsory Google Sign-In or cloud upload.\n" +
                            "• Customer information is never uploaded to any external server.\n" +
                            "• SMS alerts are sent only when enabled by the business owner and consented by the customer, supporting both Play-safe user-initiated Messages app fallback and optional direct SmsManager dispatch.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MonoSlate
                    )
                }
            },
            confirmButton = {
                MonoPrimaryButton(text = "OK", onClick = { showPrivacyDialog = false })
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MonoBlack, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MonoWhite,
                checkedTrackColor = MonoBlack,
                uncheckedThumbColor = MonoSlate,
                uncheckedTrackColor = MonoSoftGrey
            )
        )
    }
}

@Composable
fun CustomUnitsScreen(
    units: List<CustomUnitEntity>,
    onBack: () -> Unit,
    onAddUnit: (name: String, symbol: String, category: UnitCategory, factorToBase: Double) -> Unit,
    onUpdateUnit: (unit: CustomUnitEntity, name: String, symbol: String, category: UnitCategory, factorToBase: Double) -> Unit,
    onDeleteUnit: (CustomUnitEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    var showFormFor by remember { mutableStateOf<CustomUnitEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var unitToDelete by remember { mutableStateOf<CustomUnitEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MonoCanvas)) {
        MonochromeTopBar(
            title = strings.customUnits,
            subtitle = "Mass (Base KG) • Volume (Base L) • Custom",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showAddDialog = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = strings.addCustomer, tint = MonoBlack)
                }
            }
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(units, key = { it.id }) { unit ->
                val baseLabel = when (UnitCategory.fromId(unit.category)) {
                    UnitCategory.MASS -> "KG"
                    UnitCategory.VOLUME -> "Litre"
                    UnitCategory.CUSTOM -> "Base Unit"
                }
                MonochromeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${unit.name} (${unit.symbol})", style = MaterialTheme.typography.titleMedium, color = MonoBlack)
                                Surface(
                                    color = MonoSoftGrey,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, MonoBorder)
                                ) {
                                    Text(
                                        text = unit.category,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MonoBlack
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "1 ${unit.symbol} = ${unit.factorToBase} $baseLabel",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                                color = MonoSlate
                            )
                        }
                        if (!unit.isBuiltIn) {
                            Row {
                                IconButton(onClick = { showFormFor = unit }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Edit, contentDescription = strings.edit, tint = MonoBlack)
                                }
                                IconButton(onClick = { unitToDelete = unit }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = strings.delete, tint = MonoSlate)
                                }
                            }
                        } else {
                            Text("System", style = MaterialTheme.typography.labelMedium, color = MonoSlate)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || showFormFor != null) {
        val editing = showFormFor
        var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
        var symbol by remember(editing) { mutableStateOf(editing?.symbol ?: "") }
        var category by remember(editing) { mutableStateOf(editing?.let { UnitCategory.fromId(it.category) } ?: UnitCategory.MASS) }
        var factorText by remember(editing) { mutableStateOf(editing?.factorToBase?.toString() ?: "100") }

        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                showFormFor = null
            },
            containerColor = MonoWhite,
            title = {
                Text(
                    text = if (editing == null) "Add Custom Unit" else "Edit Custom Unit",
                    style = MaterialTheme.typography.titleLarge,
                    color = MonoBlack
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MonoTextField(value = name, onValueChange = { name = it }, label = "Unit Name (e.g. Quintal / Bori)")
                    MonoTextField(value = symbol, onValueChange = { symbol = it }, label = "Symbol (e.g. QTL / BAG)")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MonoChip("MASS", category == UnitCategory.MASS, { category = UnitCategory.MASS })
                        MonoChip("VOLUME", category == UnitCategory.VOLUME, { category = UnitCategory.VOLUME })
                        MonoChip("CUSTOM", category == UnitCategory.CUSTOM, { category = UnitCategory.CUSTOM })
                    }
                    val baseName = when (category) {
                        UnitCategory.MASS -> "KG"
                        UnitCategory.VOLUME -> "Litre"
                        UnitCategory.CUSTOM -> "Base Unit"
                    }
                    MonoTextField(
                        value = factorText,
                        onValueChange = { factorText = it },
                        label = "1 Unit = ? $baseName",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            },
            confirmButton = {
                MonoPrimaryButton(
                    text = strings.save,
                    onClick = {
                        val factor = factorText.toDoubleOrNull() ?: return@MonoPrimaryButton
                        if (name.isNotBlank() && symbol.isNotBlank() && factor > 0.0) {
                            if (editing == null) {
                                onAddUnit(name, symbol, category, factor)
                            } else {
                                onUpdateUnit(editing, name, symbol, category, factor)
                            }
                            showAddDialog = false
                            showFormFor = null
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddDialog = false
                    showFormFor = null
                }) {
                    Text(strings.cancel, color = MonoSlate)
                }
            }
        )
    }

    unitToDelete?.let { u ->
        ConfirmDeleteDialog(
            title = strings.confirmDelete,
            body = "Delete custom unit ${u.name} (${u.symbol})?",
            onDismiss = { unitToDelete = null },
            onConfirm = {
                onDeleteUnit(u)
                unitToDelete = null
            }
        )
    }
}
