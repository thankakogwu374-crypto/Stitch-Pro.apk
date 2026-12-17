package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.MeasurementProfileEntity
import com.example.domain.model.CustomMeasurementField
import com.example.domain.model.MeasurementUnit
import com.example.ui.StitchProViewModel
import com.example.ui.components.AtelierCard
import com.example.ui.components.AtelierSearchBar
import com.example.ui.components.EmptyAtelierState
import com.example.ui.components.StitchProConfirmDialog
import com.example.ui.components.StitchProDatePickerDialog
import com.example.ui.components.StitchProTopBar
import com.example.util.Formatters

@Composable
fun MeasurementsDirectoryScreen(
    customers: List<CustomerEntity>,
    measurements: List<MeasurementProfileEntity>,
    viewModel: StitchProViewModel,
    onBack: () -> Unit,
    onOpenEditor: (customerId: Long?, measurementId: Long?) -> Unit
) {
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    var deletingProfile by remember { mutableStateOf<MeasurementProfileEntity?>(null) }

    val customerMap = remember(customers) { customers.associateBy { it.id } }
    val filtered = remember(measurements, customers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) measurements
        else measurements.filter { m ->
            val custName = customerMap[m.customerId]?.fullName?.lowercase().orEmpty()
            m.profileName.lowercase().contains(q) || custName.contains(q)
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onOpenEditor(null, null) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_measurement")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add measurement profile")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            StitchProTopBar(
                title = "Body Measurements",
                subtitle = "${measurements.size} saved profiles",
                onBack = onBack
            )

            AtelierSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search by customer or profile name...",
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                EmptyAtelierState(
                    title = "No Measurement Records",
                    message = if (customers.isEmpty()) {
                        "Register a customer first, then record their upper body, lower body, and dress measurements."
                    } else {
                        "Record upper body, lower body, dress, and custom measurements for any customer."
                    },
                    actionLabel = if (customers.isNotEmpty()) "Record Measurements" else null,
                    onAction = if (customers.isNotEmpty()) {
                        { onOpenEditor(null, null) }
                    } else null
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { profile ->
                        val cust = customerMap[profile.customerId]
                        MeasurementSummaryCard(
                            profile = profile,
                            customerName = cust?.fullName ?: "Customer",
                            onEdit = { onOpenEditor(profile.customerId, profile.id) },
                            onDelete = { deletingProfile = profile }
                        )
                    }
                }
            }
        }
    }

    deletingProfile?.let { m ->
        StitchProConfirmDialog(
            title = "Delete Measurement Profile?",
            message = "Delete '${m.profileName}'? Existing orders referencing it will remain intact.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteMeasurement(m)
                deletingProfile = null
            },
            onDismiss = { deletingProfile = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeasurementSummaryCard(
    profile: MeasurementProfileEntity,
    customerName: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val unitLabel = MeasurementUnit.fromCode(profile.unit).shortLabel
    val customFields = remember(profile.customFieldsJson) {
        Formatters.parseCustomFields(profile.customFieldsJson)
    }
    val highlights = remember(profile) {
        listOfNotNull(
            profile.shoulder?.let { "Shoulder: ${Formatters.formatNumber(it)} $unitLabel" },
            profile.bustChest?.let { "Bust/Chest: ${Formatters.formatNumber(it)} $unitLabel" },
            profile.waist?.let { "Waist: ${Formatters.formatNumber(it)} $unitLabel" },
            profile.hip?.let { "Hip: ${Formatters.formatNumber(it)} $unitLabel" },
            profile.trouserLength?.let { "Trouser Len: ${Formatters.formatNumber(it)} $unitLabel" },
            profile.fullGownLength?.let { "Gown Len: ${Formatters.formatNumber(it)} $unitLabel" }
        )
    }

    AtelierCard(onClick = onEdit, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customerName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = profile.profileName,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Recorded ${Formatters.formatDate(profile.recordedAt)} • Unit: ${MeasurementUnit.fromCode(profile.unit).label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit measurements")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete measurements")
                }
            }
        }
        if (highlights.isNotEmpty() || customFields.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                highlights.forEach { h ->
                    FilterChip(
                        selected = true,
                        onClick = onEdit,
                        label = { Text(h, style = MaterialTheme.typography.labelSmall) }
                    )
                }
                customFields.take(3).forEach { cf ->
                    FilterChip(
                        selected = false,
                        onClick = onEdit,
                        label = { Text("${cf.name}: ${cf.value}", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
        if (!profile.notes.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Note: ${profile.notes}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementEditorScreen(
    customers: List<CustomerEntity>,
    initialCustomerId: Long?,
    existingProfile: MeasurementProfileEntity?,
    defaultUnit: MeasurementUnit,
    viewModel: StitchProViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedCustomerId by remember {
        mutableLongStateOf(
            existingProfile?.customerId ?: initialCustomerId ?: customers.firstOrNull()?.id ?: 0L
        )
    }
    var customerDropdownExpanded by remember { mutableStateOf(false) }

    var profileName by remember { mutableStateOf(existingProfile?.profileName ?: "Standard Fit") }
    var unit by remember {
        mutableStateOf(
            existingProfile?.let { MeasurementUnit.fromCode(it.unit) } ?: defaultUnit
        )
    }
    var recordedAt by remember { mutableLongStateOf(existingProfile?.recordedAt ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    fun dStr(v: Double?): String = if (v == null) "" else Formatters.formatNumber(v)

    // Upper Body
    var shoulder by remember { mutableStateOf(dStr(existingProfile?.shoulder)) }
    var bustChest by remember { mutableStateOf(dStr(existingProfile?.bustChest)) }
    var underBust by remember { mutableStateOf(dStr(existingProfile?.underBust)) }
    var waist by remember { mutableStateOf(dStr(existingProfile?.waist)) }
    var upperWaist by remember { mutableStateOf(dStr(existingProfile?.upperWaist)) }
    var hip by remember { mutableStateOf(dStr(existingProfile?.hip)) }
    var armhole by remember { mutableStateOf(dStr(existingProfile?.armhole)) }
    var sleeveLength by remember { mutableStateOf(dStr(existingProfile?.sleeveLength)) }
    var sleeveCircumference by remember { mutableStateOf(dStr(existingProfile?.sleeveCircumference)) }
    var neck by remember { mutableStateOf(dStr(existingProfile?.neck)) }
    var backLength by remember { mutableStateOf(dStr(existingProfile?.backLength)) }
    var frontLength by remember { mutableStateOf(dStr(existingProfile?.frontLength)) }

    // Lower Body
    var trouserWaist by remember { mutableStateOf(dStr(existingProfile?.trouserWaist)) }
    var lowerHip by remember { mutableStateOf(dStr(existingProfile?.lowerHip)) }
    var thigh by remember { mutableStateOf(dStr(existingProfile?.thigh)) }
    var knee by remember { mutableStateOf(dStr(existingProfile?.knee)) }
    var trouserLength by remember { mutableStateOf(dStr(existingProfile?.trouserLength)) }
    var inseam by remember { mutableStateOf(dStr(existingProfile?.inseam)) }
    var crotch by remember { mutableStateOf(dStr(existingProfile?.crotch)) }
    var ankle by remember { mutableStateOf(dStr(existingProfile?.ankle)) }

    // Dress & Other
    var fullGownLength by remember { mutableStateOf(dStr(existingProfile?.fullGownLength)) }
    var skirtLength by remember { mutableStateOf(dStr(existingProfile?.skirtLength)) }
    var blouseLength by remember { mutableStateOf(dStr(existingProfile?.blouseLength)) }
    var shoulderToBust by remember { mutableStateOf(dStr(existingProfile?.shoulderToBust)) }
    var shoulderToWaist by remember { mutableStateOf(dStr(existingProfile?.shoulderToWaist)) }
    var shoulderToKnee by remember { mutableStateOf(dStr(existingProfile?.shoulderToKnee)) }

    var notes by remember { mutableStateOf(existingProfile?.notes ?: "") }
    val customFields = remember {
        mutableStateListOf<CustomMeasurementField>().apply {
            addAll(Formatters.parseCustomFields(existingProfile?.customFieldsJson))
        }
    }
    var newCustomName by remember { mutableStateOf("") }
    var newCustomValue by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun convertField(raw: String, from: MeasurementUnit, to: MeasurementUnit): String {
        val parsed = raw.toDoubleOrNull() ?: return raw
        val converted = Formatters.convertMeasurement(parsed, from, to) ?: return raw
        return Formatters.formatNumber(converted)
    }

    fun switchUnit(newUnit: MeasurementUnit) {
        if (newUnit == unit) return
        val from = unit
        shoulder = convertField(shoulder, from, newUnit)
        bustChest = convertField(bustChest, from, newUnit)
        underBust = convertField(underBust, from, newUnit)
        waist = convertField(waist, from, newUnit)
        upperWaist = convertField(upperWaist, from, newUnit)
        hip = convertField(hip, from, newUnit)
        armhole = convertField(armhole, from, newUnit)
        sleeveLength = convertField(sleeveLength, from, newUnit)
        sleeveCircumference = convertField(sleeveCircumference, from, newUnit)
        neck = convertField(neck, from, newUnit)
        backLength = convertField(backLength, from, newUnit)
        frontLength = convertField(frontLength, from, newUnit)
        trouserWaist = convertField(trouserWaist, from, newUnit)
        lowerHip = convertField(lowerHip, from, newUnit)
        thigh = convertField(thigh, from, newUnit)
        knee = convertField(knee, from, newUnit)
        trouserLength = convertField(trouserLength, from, newUnit)
        inseam = convertField(inseam, from, newUnit)
        crotch = convertField(crotch, from, newUnit)
        ankle = convertField(ankle, from, newUnit)
        fullGownLength = convertField(fullGownLength, from, newUnit)
        skirtLength = convertField(skirtLength, from, newUnit)
        blouseLength = convertField(blouseLength, from, newUnit)
        shoulderToBust = convertField(shoulderToBust, from, newUnit)
        shoulderToWaist = convertField(shoulderToWaist, from, newUnit)
        shoulderToKnee = convertField(shoulderToKnee, from, newUnit)
        unit = newUnit
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StitchProTopBar(
            title = if (existingProfile == null) "Record Measurements" else "Edit Measurements",
            subtitle = "Unit: ${unit.label}",
            onBack = onBack
        )

        if (customers.isEmpty()) {
            EmptyAtelierState(
                title = "No Customers Registered",
                message = "Register a customer first before recording their body measurements."
            )
            return
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val selectedCustomer = customers.firstOrNull { it.id == selectedCustomerId }
            ExposedDropdownMenuBox(
                expanded = customerDropdownExpanded,
                onExpandedChange = { if (existingProfile == null) customerDropdownExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedCustomer?.let { "${it.fullName} (${it.customerCode})" } ?: "Select Customer",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Customer *") },
                    trailingIcon = {
                        if (existingProfile == null) {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerDropdownExpanded)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = customerDropdownExpanded,
                    onDismissRequest = { customerDropdownExpanded = false }
                ) {
                    customers.forEach { customer ->
                        DropdownMenuItem(
                            text = { Text("${customer.fullName} (${customer.phoneNumber})") },
                            onClick = {
                                selectedCustomerId = customer.id
                                customerDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = profileName,
                onValueChange = { profileName = it; errorMsg = null },
                label = { Text("Measurement Profile Name *") },
                placeholder = { Text("e.g., Standard Fit, Wedding Agbada") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("measurement_profile_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                    MeasurementUnit.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = unit == option,
                            onClick = { switchUnit(option) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = MeasurementUnit.entries.size
                            ),
                            modifier = Modifier.testTag("unit_toggle_${option.code}")
                        ) {
                            Text(option.shortLabel.uppercase(), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                OutlinedButton(onClick = { showDatePicker = true }) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(Formatters.formatDateShort(recordedAt))
                }
            }

            MeasurementSectionCard("UPPER BODY (${unit.shortLabel})") {
                MeasurementRowPair(
                    "Shoulder", shoulder, { shoulder = it },
                    "Bust / Chest", bustChest, { bustChest = it },
                    tag1 = "measure_shoulder_input",
                    tag2 = "measure_bust_input"
                )
                MeasurementRowPair(
                    "Under Bust", underBust, { underBust = it },
                    "Waist", waist, { waist = it },
                    tag2 = "measure_waist_input"
                )
                MeasurementRowPair(
                    "Upper Waist", upperWaist, { upperWaist = it },
                    "Hip", hip, { hip = it },
                    tag2 = "measure_hip_input"
                )
                MeasurementRowPair(
                    "Armhole", armhole, { armhole = it },
                    "Sleeve Length", sleeveLength, { sleeveLength = it }
                )
                MeasurementRowPair(
                    "Sleeve Circum.", sleeveCircumference, { sleeveCircumference = it },
                    "Neck", neck, { neck = it }
                )
                MeasurementRowPair(
                    "Back Length", backLength, { backLength = it },
                    "Front Length", frontLength, { frontLength = it }
                )
            }

            MeasurementSectionCard("LOWER BODY (${unit.shortLabel})") {
                MeasurementRowPair(
                    "Trouser Waist", trouserWaist, { trouserWaist = it },
                    "Hip (Lower)", lowerHip, { lowerHip = it }
                )
                MeasurementRowPair(
                    "Thigh", thigh, { thigh = it },
                    "Knee", knee, { knee = it }
                )
                MeasurementRowPair(
                    "Trouser Length", trouserLength, { trouserLength = it },
                    "Inseam", inseam, { inseam = it }
                )
                MeasurementRowPair(
                    "Crotch", crotch, { crotch = it },
                    "Ankle", ankle, { ankle = it }
                )
            }

            MeasurementSectionCard("DRESS & OTHER MEASUREMENTS (${unit.shortLabel})") {
                MeasurementRowPair(
                    "Full Gown Length", fullGownLength, { fullGownLength = it },
                    "Skirt Length", skirtLength, { skirtLength = it }
                )
                MeasurementRowPair(
                    "Blouse Length", blouseLength, { blouseLength = it },
                    "Shoulder to Bust", shoulderToBust, { shoulderToBust = it }
                )
                MeasurementRowPair(
                    "Shoulder to Waist", shoulderToWaist, { shoulderToWaist = it },
                    "Shoulder to Knee", shoulderToKnee, { shoulderToKnee = it }
                )
            }

            AtelierCard {
                Text(
                    text = "CUSTOM MEASUREMENT FIELDS",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                customFields.forEachIndexed { idx, field ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${field.name}: ${field.value} ${unit.shortLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        IconButton(onClick = { customFields.removeAt(idx) }) {
                            Icon(Icons.Default.Close, contentDescription = "Remove custom field")
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newCustomName,
                        onValueChange = { newCustomName = it },
                        label = { Text("Field Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = newCustomValue,
                        onValueChange = { newCustomValue = it },
                        label = { Text("Value") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                    OutlinedButton(
                        onClick = {
                            if (newCustomName.isNotBlank() && newCustomValue.isNotBlank()) {
                                customFields.add(CustomMeasurementField(newCustomName.trim(), newCustomValue.trim()))
                                newCustomName = ""
                                newCustomValue = ""
                            }
                        }
                    ) {
                        Text("Add")
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Measurement Notes") },
                placeholder = { Text("Posture notes, fitting preferences, ease allowances...") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    if (selectedCustomerId == 0L) {
                        errorMsg = "Please select a customer."
                        return@Button
                    }
                    if (profileName.isBlank()) {
                        errorMsg = "Please enter a measurement profile name."
                        return@Button
                    }
                    val entity = MeasurementProfileEntity(
                        id = existingProfile?.id ?: 0L,
                        customerId = selectedCustomerId,
                        profileName = profileName.trim(),
                        unit = unit.code,
                        recordedAt = recordedAt,
                        shoulder = shoulder.toDoubleOrNull(),
                        bustChest = bustChest.toDoubleOrNull(),
                        underBust = underBust.toDoubleOrNull(),
                        waist = waist.toDoubleOrNull(),
                        upperWaist = upperWaist.toDoubleOrNull(),
                        hip = hip.toDoubleOrNull(),
                        armhole = armhole.toDoubleOrNull(),
                        sleeveLength = sleeveLength.toDoubleOrNull(),
                        sleeveCircumference = sleeveCircumference.toDoubleOrNull(),
                        neck = neck.toDoubleOrNull(),
                        backLength = backLength.toDoubleOrNull(),
                        frontLength = frontLength.toDoubleOrNull(),
                        trouserWaist = trouserWaist.toDoubleOrNull(),
                        lowerHip = lowerHip.toDoubleOrNull(),
                        thigh = thigh.toDoubleOrNull(),
                        knee = knee.toDoubleOrNull(),
                        trouserLength = trouserLength.toDoubleOrNull(),
                        inseam = inseam.toDoubleOrNull(),
                        crotch = crotch.toDoubleOrNull(),
                        ankle = ankle.toDoubleOrNull(),
                        fullGownLength = fullGownLength.toDoubleOrNull(),
                        skirtLength = skirtLength.toDoubleOrNull(),
                        blouseLength = blouseLength.toDoubleOrNull(),
                        shoulderToBust = shoulderToBust.toDoubleOrNull(),
                        shoulderToWaist = shoulderToWaist.toDoubleOrNull(),
                        shoulderToKnee = shoulderToKnee.toDoubleOrNull(),
                        customFieldsJson = Formatters.toCustomFieldsJson(customFields),
                        notes = notes.trim().ifBlank { null },
                        isDemo = existingProfile?.isDemo ?: false
                    )
                    viewModel.saveMeasurement(entity) { onBack() }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_measurement_button")
            ) {
                Icon(Icons.Default.Straighten, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Measurement Profile")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        StitchProDatePickerDialog(
            initialTimestamp = recordedAt,
            onDateSelected = { recordedAt = it },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
private fun MeasurementSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    AtelierCard {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary
        )
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}

@Composable
private fun MeasurementRowPair(
    label1: String,
    val1: String,
    onVal1: (String) -> Unit,
    label2: String,
    val2: String,
    onVal2: (String) -> Unit,
    tag1: String? = null,
    tag2: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = val1,
            onValueChange = onVal1,
            label = { Text(label1, style = MaterialTheme.typography.bodySmall) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .then(if (tag1 != null) Modifier.testTag(tag1) else Modifier)
        )
        OutlinedTextField(
            value = val2,
            onValueChange = onVal2,
            label = { Text(label2, style = MaterialTheme.typography.bodySmall) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .then(if (tag2 != null) Modifier.testTag(tag2) else Modifier)
        )
    }
}
