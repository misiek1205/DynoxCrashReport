package com.dynox.crashreport.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dynox.crashreport.R
import com.dynox.crashreport.data.CrashReportPdfExporter
import com.dynox.crashreport.data.DocumentOcrEngine
import com.dynox.crashreport.data.MlKitDocumentOcrEngine
import com.dynox.crashreport.domain.CollisionSketchState
import com.dynox.crashreport.domain.CrashStatementDraft
import com.dynox.crashreport.domain.DocumentOcrParser
import com.dynox.crashreport.domain.PartyInfo
import com.dynox.crashreport.domain.SampleStatementFactory
import com.dynox.crashreport.domain.StatementTemplate
import com.dynox.crashreport.ui.components.CrashReportTestTags
import com.dynox.crashreport.ui.components.DamageZoneChips
import com.dynox.crashreport.ui.components.SectionCard
import kotlinx.coroutines.launch
import java.io.File

private enum class ScanTarget { CULPRIT, VICTIM }

@Composable
fun StatementScreen(
    draft: CrashStatementDraft,
    sketch: CollisionSketchState,
    myProfile: PartyInfo,
    ocrEngine: DocumentOcrEngine,
    isPolish: Boolean,
    onDraftChange: (CrashStatementDraft) -> Unit,
    enableTestScanButton: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var scanTarget by remember { mutableStateOf(ScanTarget.CULPRIT) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showScanPicker by remember { mutableStateOf<ScanTarget?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var scanStatus by remember { mutableStateOf<String?>(null) }
    var exportedPdf by remember { mutableStateOf<File?>(null) }
    var pdfError by remember { mutableStateOf(false) }

    val scanFoundFmt = stringResource(R.string.stmt_scan_found)
    val scanNoneMsg = stringResource(R.string.stmt_scan_none)
    val shareTitle = stringResource(R.string.stmt_title)

    fun runOcrOnUri(uri: Uri, target: ScanTarget) {
        scope.launch {
            isScanning = true
            scanStatus = null
            val raw = ocrEngine.recognizeFromUri(uri).getOrDefault("")
            val parsed = DocumentOcrParser.parse(raw)
            isScanning = false
            if (parsed.foundCount > 0) {
                val updated = if (target == ScanTarget.CULPRIT) {
                    draft.copy(culprit = draft.culprit.applyOcr(parsed))
                } else {
                    draft.copy(victim = draft.victim.applyOcr(parsed))
                }
                onDraftChange(updated)
                scanStatus = String.format(scanFoundFmt, parsed.foundCount)
            } else {
                scanStatus = scanNoneMsg
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) {
            runOcrOnUri(uri, scanTarget)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            runOcrOnUri(uri, scanTarget)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag(CrashReportTestTags.STATEMENT_LIST),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.stmt_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.stmt_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatementTemplate.entries.forEach { tpl ->
                        FilterChip(
                            selected = draft.template == tpl,
                            onClick = { onDraftChange(draft.copy(template = tpl)) },
                            label = { Text(if (isPolish) tpl.labelPl else tpl.labelEn, maxLines = 1) },
                            modifier = Modifier.weight(1f).testTag("tpl_${tpl.name}"),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = {
                            exportedPdf = null
                            onDraftChange(SampleStatementFactory.createSample(isPolish))
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag(CrashReportTestTags.STATEMENT_SAMPLE_BTN),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.stmt_sample))
                    }
                    IconButton(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier.testTag(CrashReportTestTags.STATEMENT_CLEAR_BTN),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.stmt_clear))
                    }
                }
                if (isScanning) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(stringResource(R.string.stmt_scanning), style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (!scanStatus.isNullOrBlank()) {
                    Text(
                        text = scanStatus.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (enableTestScanButton) {
                    OutlinedButton(
                        onClick = { runOcrOnUri(Uri.parse("content://test/policy.jpg"), ScanTarget.CULPRIT) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(CrashReportTestTags.STATEMENT_SCAN_TEST_BTN),
                    ) {
                        Text("Test OCR Culprit")
                    }
                }
            }
        }

        item(key = "scene") {
            SectionCard(title = stringResource(R.string.stmt_scene_title)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.dateIso,
                        onValueChange = { onDraftChange(draft.copy(dateIso = it)) },
                        label = { Text(stringResource(R.string.stmt_date)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = draft.timeHm,
                        onValueChange = { onDraftChange(draft.copy(timeHm = it)) },
                        label = { Text(stringResource(R.string.stmt_time)) },
                        singleLine = true,
                        modifier = Modifier.weight(0.75f),
                    )
                }
                OutlinedTextField(
                    value = draft.location,
                    onValueChange = { onDraftChange(draft.copy(location = it)) },
                    label = { Text(stringResource(R.string.stmt_location)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item(key = "culprit") {
            PartyEditorCard(
                title = stringResource(R.string.stmt_culprit_title),
                accent = MaterialTheme.colorScheme.error,
                party = draft.culprit,
                scanTag = CrashReportTestTags.STATEMENT_SCAN_CULPRIT_BTN,
                onScanClick = { showScanPicker = ScanTarget.CULPRIT },
                showApplyProfile = false,
                onApplyProfile = {},
                onPartyChange = { onDraftChange(draft.copy(culprit = it)) },
                fieldPrefix = "culprit",
            )
        }

        item(key = "victim") {
            PartyEditorCard(
                title = stringResource(R.string.stmt_victim_title),
                accent = MaterialTheme.colorScheme.primary,
                party = draft.victim,
                scanTag = CrashReportTestTags.STATEMENT_SCAN_VICTIM_BTN,
                onScanClick = { showScanPicker = ScanTarget.VICTIM },
                showApplyProfile = myProfile.isFilled(),
                onApplyProfile = { onDraftChange(draft.copy(victim = myProfile)) },
                onPartyChange = { onDraftChange(draft.copy(victim = it)) },
                fieldPrefix = "victim",
            )
        }

        item(key = "damage") {
            SectionCard(title = stringResource(R.string.stmt_damage_title)) {
                DamageZoneChips(
                    selectedIds = draft.damagedZones,
                    isPolish = isPolish,
                    onToggle = { id ->
                        val next = draft.damagedZones.toMutableSet()
                        if (!next.add(id)) next.remove(id)
                        onDraftChange(draft.copy(damagedZones = next))
                    },
                )
                OutlinedTextField(
                    value = draft.circumstances,
                    onValueChange = { onDraftChange(draft.copy(circumstances = it)) },
                    label = { Text(stringResource(R.string.stmt_circumstances)) },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.witnessName,
                        onValueChange = { onDraftChange(draft.copy(witnessName = it)) },
                        label = { Text(stringResource(R.string.stmt_witness_name)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = draft.witnessPhone,
                        onValueChange = { onDraftChange(draft.copy(witnessPhone = it)) },
                        label = { Text(stringResource(R.string.stmt_witness_phone)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.stmt_police_called),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = draft.policeCalled,
                        onCheckedChange = { onDraftChange(draft.copy(policeCalled = it)) },
                    )
                }
            }
        }

        item(key = "export") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        pdfError = false
                        CrashReportPdfExporter.exportPdf(context, draft, sketch)
                            .onSuccess { exportedPdf = it }
                            .onFailure { pdfError = true }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(CrashReportTestTags.STATEMENT_EXPORT_PDF_BTN),
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.stmt_export_pdf), fontWeight = FontWeight.Bold)
                }

                if (pdfError) {
                    Text(
                        text = stringResource(R.string.stmt_pdf_err),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                exportedPdf?.let { file ->
                    Text(
                        text = stringResource(R.string.stmt_pdf_ok, file.name),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { CrashReportPdfExporter.openPdf(context, file) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag(CrashReportTestTags.STATEMENT_OPEN_PDF_BTN),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.stmt_open_pdf))
                        }
                        Button(
                            onClick = { CrashReportPdfExporter.sharePdf(context, file, shareTitle) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag(CrashReportTestTags.STATEMENT_SHARE_PDF_BTN),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.stmt_share_pdf))
                        }
                    }
                }
            }
        }
    }

    showScanPicker?.let { target ->
        AlertDialog(
            onDismissRequest = { showScanPicker = null },
            title = { Text(stringResource(R.string.stmt_scan_doc)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            scanTarget = target
                            showScanPicker = null
                            val uri = MlKitDocumentOcrEngine.createCameraCaptureUri(context)
                            pendingCameraUri = uri
                            cameraLauncher.launch(uri)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.stmt_scan_camera))
                    }
                    OutlinedButton(
                        onClick = {
                            scanTarget = target
                            showScanPicker = null
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.stmt_scan_gallery))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showScanPicker = null }) {
                    Text(stringResource(R.string.stmt_cancel))
                }
            },
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.stmt_clear_title)) },
            text = { Text(stringResource(R.string.stmt_clear_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        exportedPdf = null
                        scanStatus = null
                        onDraftChange(CrashStatementDraft(template = draft.template))
                    },
                    modifier = Modifier.testTag(CrashReportTestTags.STATEMENT_CLEAR_CONFIRM),
                ) {
                    Text(
                        stringResource(R.string.stmt_confirm_clear),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(R.string.stmt_cancel))
                }
            },
        )
    }
}

@Composable
private fun PartyEditorCard(
    title: String,
    accent: androidx.compose.ui.graphics.Color,
    party: PartyInfo,
    scanTag: String,
    onScanClick: () -> Unit,
    showApplyProfile: Boolean,
    onApplyProfile: () -> Unit,
    onPartyChange: (PartyInfo) -> Unit,
    fieldPrefix: String,
) {
    SectionCard(title = title, accentBorder = accent) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onScanClick,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag(scanTag),
            ) {
                Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.stmt_scan_doc), maxLines = 1)
            }
            if (showApplyProfile) {
                OutlinedButton(
                    onClick = onApplyProfile,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(CrashReportTestTags.STATEMENT_APPLY_PROFILE_BTN),
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.stmt_apply_profile), maxLines = 1)
                }
            }
        }
        OutlinedTextField(
            value = party.fullName,
            onValueChange = { onPartyChange(party.copy(fullName = it)) },
            label = { Text(stringResource(R.string.stmt_full_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("${fieldPrefix}_name"),
        )
        OutlinedTextField(
            value = party.address,
            onValueChange = { onPartyChange(party.copy(address = it)) },
            label = { Text(stringResource(R.string.stmt_address)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = party.phone,
                onValueChange = { onPartyChange(party.copy(phone = it)) },
                label = { Text(stringResource(R.string.stmt_phone)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = party.idOrLicenseNumber,
                onValueChange = { onPartyChange(party.copy(idOrLicenseNumber = it)) },
                label = { Text(stringResource(R.string.stmt_license)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = party.vehicleMakeModel,
                onValueChange = { onPartyChange(party.copy(vehicleMakeModel = it)) },
                label = { Text(stringResource(R.string.stmt_vehicle)) },
                singleLine = true,
                modifier = Modifier.weight(1.2f),
            )
            OutlinedTextField(
                value = party.plateNumber,
                onValueChange = { onPartyChange(party.copy(plateNumber = it.uppercase())) },
                label = { Text(stringResource(R.string.stmt_plate)) },
                singleLine = true,
                modifier = Modifier.weight(0.9f).testTag("${fieldPrefix}_plate"),
            )
        }
        OutlinedTextField(
            value = party.vin,
            onValueChange = { onPartyChange(party.copy(vin = it.uppercase())) },
            label = { Text(stringResource(R.string.stmt_vin)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = party.insurerName,
                onValueChange = { onPartyChange(party.copy(insurerName = it)) },
                label = { Text(stringResource(R.string.stmt_insurer)) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("${fieldPrefix}_insurer"),
            )
            OutlinedTextField(
                value = party.policyNumber,
                onValueChange = { onPartyChange(party.copy(policyNumber = it)) },
                label = { Text(stringResource(R.string.stmt_policy)) },
                singleLine = true,
                modifier = Modifier.weight(1.1f).testTag("${fieldPrefix}_policy"),
            )
        }
        OutlinedTextField(
            value = party.policyValidUntil,
            onValueChange = { onPartyChange(party.copy(policyValidUntil = it)) },
            label = { Text(stringResource(R.string.stmt_policy_valid)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
