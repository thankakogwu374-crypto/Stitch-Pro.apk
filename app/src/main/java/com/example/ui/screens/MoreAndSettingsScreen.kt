package com.example.ui.screens

import android.Manifest
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.backup.BackupSummary
import com.example.data.backup.RestoreMode
import com.example.data.preferences.BusinessPreferences
import com.example.domain.model.CurrencyOption
import com.example.domain.model.MeasurementUnit
import com.example.domain.model.ThemeMode
import com.example.notifications.DeliveryReminderManager
import com.example.ui.StitchProViewModel
import com.example.ui.components.AtelierCard
import com.example.ui.components.StitchProTopBar
import com.example.util.Formatters
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MoreHubScreen(
    businessName: String,
    onOpenMeasurements: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        StitchProTopBar(
            title = "Studio Tools",
            subtitle = businessName
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                MoreMenuRow(
                    title = "Body Measurements",
                    subtitle = "Upper body, lower body, dress & custom profiles",
                    icon = Icons.Default.Straighten,
                    onClick = onOpenMeasurements,
                    testTag = "more_measurements"
                )
            }
            item {
                MoreMenuRow(
                    title = "Delivery Calendar",
                    subtitle = "Daily, weekly, monthly & overdue garment schedules",
                    icon = Icons.Default.CalendarMonth,
                    onClick = onOpenCalendar,
                    testTag = "more_calendar"
                )
            }
            item {
                MoreMenuRow(
                    title = "Inventory Management",
                    subtitle = "Fabrics, threads, buttons, zips & low-stock alerts",
                    icon = Icons.Default.Inventory2,
                    onClick = onOpenInventory,
                    testTag = "more_inventory"
                )
            }
            item {
                MoreMenuRow(
                    title = "Business Expenses",
                    subtitle = "Track workshop costs & calculate net profit",
                    icon = Icons.Default.ReceiptLong,
                    onClick = onOpenExpenses,
                    testTag = "more_expenses"
                )
            }
            item {
                MoreMenuRow(
                    title = "Business Reports",
                    subtitle = "Revenue summaries, top categories & customer history",
                    icon = Icons.Default.Assessment,
                    onClick = onOpenReports,
                    testTag = "more_reports"
                )
            }
            item {
                MoreMenuRow(
                    title = "Backup & Restore",
                    subtitle = "Export & restore all records and photographs locally",
                    icon = Icons.Default.Backup,
                    onClick = onOpenBackup,
                    testTag = "more_backup"
                )
            }
            item {
                MoreMenuRow(
                    title = "Settings",
                    subtitle = "Fashion house profile, currency, theme & reminders",
                    icon = Icons.Default.Settings,
                    onClick = onOpenSettings,
                    testTag = "more_settings"
                )
            }
        }
    }
}

@Composable
private fun MoreMenuRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    AtelierCard(
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun BackupAndRestoreScreen(
    viewModel: StitchProViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var lastBackupSummary by remember { mutableStateOf<BackupSummary?>(null) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var pendingRestorePreview by remember { mutableStateOf<BackupSummary?>(null) }
    var selectedRestoreMode by remember { mutableStateOf(RestoreMode.MERGE_KEEP_EXISTING) }
    var restoreError by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri) { result ->
                result.onSuccess { lastBackupSummary = it }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectBackup(uri) { result ->
                result.onSuccess { summary ->
                    pendingRestoreUri = uri
                    pendingRestorePreview = summary
                    restoreError = null
                }.onFailure { err ->
                    restoreError = err.message ?: "Invalid backup file selected."
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StitchProTopBar(
            title = "Backup & Restore",
            subtitle = "Offline ZIP archive with all photos",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AtelierCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CloudUpload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Export Full Studio Backup", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Saves all customers, body measurements, clothing orders, payments, inventory, expenses, preferences, and attached photographs into a single portable ZIP backup file on your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                            exportLauncher.launch("StitchPro_Backup_$stamp.zip")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_backup_button")
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export Backup File")
                    }
                    lastBackupSummary?.let { s ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Last exported: ${s.customerCount} customers, ${s.orderCount} orders, ${s.paymentCount} payments, ${s.photoCount} photos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            item {
                AtelierCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CloudDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Restore from Backup", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Select a previously exported StitchPro backup file. Every file is validated before any records are imported, and you will confirm before anything changes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_backup_button")
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Select Backup File to Restore")
                    }

                    if (restoreError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = restoreError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }

    val preview = pendingRestorePreview
    val uri = pendingRestoreUri
    if (preview != null && uri != null) {
        AlertDialog(
            onDismissRequest = {
                pendingRestoreUri = null
                pendingRestorePreview = null
            },
            title = { Text("Confirm Backup Restore", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Studio: ${preview.businessName}\nExported: ${Formatters.formatDateTime(preview.exportedAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Contains ${preview.customerCount} customers, ${preview.measurementCount} measurements, ${preview.orderCount} orders, ${preview.paymentCount} payments, ${preview.inventoryCount} inventory items, ${preview.expenseCount} expenses, and ${preview.photoCount} photos.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    HorizontalDivider()
                    Text("Restore Mode:", style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedRestoreMode == RestoreMode.MERGE_KEEP_EXISTING,
                            onClick = { selectedRestoreMode = RestoreMode.MERGE_KEEP_EXISTING }
                        )
                        Text(
                            text = "Merge safely (keep existing customers & add missing records)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedRestoreMode == RestoreMode.REPLACE_ALL,
                            onClick = { selectedRestoreMode = RestoreMode.REPLACE_ALL }
                        )
                        Text(
                            text = "Overwrite all current data with this backup",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.restoreBackup(uri, selectedRestoreMode) {
                            pendingRestoreUri = null
                            pendingRestorePreview = null
                        }
                    },
                    colors = if (selectedRestoreMode == RestoreMode.REPLACE_ALL) {
                        ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    } else {
                        ButtonDefaults.buttonColors()
                    }
                ) {
                    Text(if (selectedRestoreMode == RestoreMode.REPLACE_ALL) "Overwrite & Restore" else "Merge & Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingRestoreUri = null
                    pendingRestorePreview = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: BusinessPreferences,
    hasDemoData: Boolean,
    viewModel: StitchProViewModel,
    onOpenBackup: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var businessName by remember(preferences.businessName) { mutableStateOf(preferences.businessName) }
    var businessPhone by remember(preferences.businessPhone) { mutableStateOf(preferences.businessPhone) }
    var businessAddress by remember(preferences.businessAddress) { mutableStateOf(preferences.businessAddress) }
    var businessLogoPath by remember(preferences.businessLogoPath) { mutableStateOf(preferences.businessLogoPath) }
    var currencyExpanded by remember { mutableStateOf(false) }
    var reminderDays by remember(preferences.reminderDaysBefore) { mutableIntStateOf(preferences.reminderDaysBefore) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = viewModel.importLocalImage(uri, "branding")
                if (saved != null) {
                    businessLogoPath = saved
                    viewModel.updateBusinessProfile(businessName, businessPhone, businessAddress, saved)
                }
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.updateNotificationSettings(granted, reminderDays)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StitchProTopBar(
            title = "Settings",
            subtitle = "Fashion House & Preferences",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Business Profile
            item {
                AtelierCard {
                    Text(
                        text = "FASHION HOUSE PROFILE",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (businessLogoPath.isNotBlank() && File(businessLogoPath).exists()) {
                            val bmp = remember(businessLogoPath) { BitmapFactory.decodeFile(businessLogoPath) }
                            bmp?.let {
                                Image(
                                    bitmap = it.asImageBitmap(),
                                    contentDescription = "Business logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                logoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (businessLogoPath.isBlank()) "Upload Business Logo" else "Change Logo")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it },
                        label = { Text("Fashion House Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_business_name")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = businessPhone,
                        onValueChange = { businessPhone = it },
                        label = { Text("Business Phone Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = businessAddress,
                        onValueChange = { businessAddress = it },
                        label = { Text("Business Address") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            viewModel.updateBusinessProfile(
                                businessName.trim(),
                                businessPhone.trim(),
                                businessAddress.trim(),
                                businessLogoPath
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_business_profile_btn")
                    ) {
                        Text("Save Business Details")
                    }
                }
            }

            // Regional & Units
            item {
                AtelierCard {
                    Text(
                        text = "CURRENCY & MEASUREMENTS",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ExposedDropdownMenuBox(
                        expanded = currencyExpanded,
                        onExpandedChange = { currencyExpanded = it }
                    ) {
                        val currentCurr = CurrencyOption.entries.firstOrNull { it.code == preferences.currencyCode }
                            ?: CurrencyOption.NGN
                        OutlinedTextField(
                            value = currentCurr.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Default Currency") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = currencyExpanded,
                            onDismissRequest = { currencyExpanded = false }
                        ) {
                            CurrencyOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label) },
                                    onClick = {
                                        viewModel.updateCurrency(option.symbol, option.code)
                                        currencyExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Default Measurement Unit", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        MeasurementUnit.entries.forEachIndexed { idx, unit ->
                            SegmentedButton(
                                selected = preferences.defaultMeasurementUnit == unit,
                                onClick = { viewModel.updateDefaultUnit(unit) },
                                shape = SegmentedButtonDefaults.itemShape(idx, MeasurementUnit.entries.size)
                            ) {
                                Text(unit.label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Appearance
            item {
                AtelierCard {
                    Text(
                        text = "APPEARANCE",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = preferences.themeMode == mode,
                                onClick = { viewModel.updateThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size)
                            ) {
                                Text(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> "System"
                                        ThemeMode.LIGHT -> "Cream"
                                        ThemeMode.DARK -> "Dark"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            // Notifications
            item {
                AtelierCard {
                    Text(
                        text = "DELIVERY REMINDERS",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Delivery Alerts", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Local reminders before expected delivery date",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !DeliveryReminderManager.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.updateNotificationSettings(enabled, reminderDays)
                                }
                            }
                        )
                    }
                    if (preferences.notificationsEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Remind $reminderDays day(s) before delivery",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0, 1, 2, 3).forEach { d ->
                                FilledTonalButton(
                                    onClick = {
                                        reminderDays = d
                                        viewModel.updateNotificationSettings(true, d)
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(if (d == 0) "Same day" else "${d}d", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // Backup & Demo Data
            item {
                AtelierCard {
                    Text(
                        text = "DATA & BACKUPS",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenBackup,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Backup & Restore Data")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (hasDemoData) {
                        OutlinedButton(
                            onClick = { viewModel.removeDemoData() },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Remove Sample Demo Data")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { viewModel.loadDemoData() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Load Sample Demo Data")
                        }
                    }
                }
            }

            // About StitchPro
            item {
                AtelierCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("StitchPro – Fashion House Manager", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Your Fashion Business, Organised.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Version 1.0 • 100% Offline-First Local Storage. All customer records, measurements, orders, payments, inventory, and photographs stay privately on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
