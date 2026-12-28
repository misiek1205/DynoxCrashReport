package com.dynox.crashreport.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dynox.crashreport.R
import com.dynox.crashreport.domain.DamageZone

object CrashReportTestTags {
    const val NAV_SOS = "nav_sos"
    const val NAV_STATEMENT = "nav_statement"
    const val NAV_SKETCH = "nav_sketch"
    const val NAV_MORE = "nav_more"

    const val SOS_LIST = "sos_list"
    const val SOS_DIAL_112 = "sos_dial_112"
    const val SOS_UFG_BTN = "sos_ufg_btn"
    const val SOS_GO_STATEMENT_BTN = "sos_go_statement_btn"

    const val STATEMENT_LIST = "statement_list"
    const val STATEMENT_SAMPLE_BTN = "statement_sample_btn"
    const val STATEMENT_CLEAR_BTN = "statement_clear_btn"
    const val STATEMENT_CLEAR_CONFIRM = "statement_clear_confirm"
    const val STATEMENT_SCAN_CULPRIT_BTN = "statement_scan_culprit_btn"
    const val STATEMENT_SCAN_VICTIM_BTN = "statement_scan_victim_btn"
    const val STATEMENT_APPLY_PROFILE_BTN = "statement_apply_profile_btn"
    const val STATEMENT_SCAN_TEST_BTN = "statement_scan_test_btn"
    const val STATEMENT_EXPORT_PDF_BTN = "statement_export_pdf_btn"
    const val STATEMENT_OPEN_PDF_BTN = "statement_open_pdf_btn"
    const val STATEMENT_SHARE_PDF_BTN = "statement_share_pdf_btn"

    const val SKETCH_LIST = "sketch_list"
    const val SKETCH_CANVAS = "sketch_canvas"
    const val SKETCH_ROTATE_A = "sketch_rotate_a"
    const val SKETCH_ROTATE_B = "sketch_rotate_b"
    const val SKETCH_UNDO_BTN = "sketch_undo_btn"
    const val SKETCH_RESET_BTN = "sketch_reset_btn"

    const val MORE_LIST = "more_list"
    const val MORE_PROFILE_NAME = "more_profile_name"
    const val MORE_PROFILE_PLATE = "more_profile_plate"
    const val MORE_PROFILE_SAVE = "more_profile_save"
    const val MORE_PRIVACY_ROW = "more_privacy_row"
    const val DYNOX_PROMO_CARD = "dynox_promo_card"
}

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    accentBorder: Color? = null,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = accentBorder?.let { BorderStroke(1.3.dp, it.copy(alpha = 0.6f)) }
            ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = accentBorder ?: MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DamageZoneChips(
    selectedIds: Set<String>,
    isPolish: Boolean,
    onToggle: (String) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DamageZone.entries.forEach { zone ->
            FilterChip(
                selected = zone.id in selectedIds,
                onClick = { onToggle(zone.id) },
                label = { Text(if (isPolish) zone.labelPl else zone.labelEn) },
                modifier = Modifier.testTag("zone_${zone.id}"),
            )
        }
    }
}

@Composable
fun DynoxPromoCard(
    title: String,
    body: String,
    isDynoxInstalled: Boolean,
    onOpenDynox: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag(CrashReportTestTags.DYNOX_PROMO_CARD),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = scheme.primaryContainer.copy(alpha = 0.55f)),
        border = BorderStroke(1.2.dp, scheme.primary.copy(alpha = 0.55f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Sensors,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.dynox_promo_tag),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onOpenDynox,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(
                        if (isDynoxInstalled) R.string.dynox_promo_cta_open else R.string.dynox_promo_cta_install,
                    ),
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
