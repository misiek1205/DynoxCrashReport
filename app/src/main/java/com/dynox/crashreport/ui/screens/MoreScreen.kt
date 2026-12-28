package com.dynox.crashreport.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.dynox.crashreport.BuildConfig
import com.dynox.crashreport.R
import com.dynox.crashreport.data.AppLanguageMode
import com.dynox.crashreport.data.AppTextSizeMode
import com.dynox.crashreport.data.AppThemeMode
import com.dynox.crashreport.data.DynoxEcosystemLauncher
import com.dynox.crashreport.data.UserPreferences
import com.dynox.crashreport.domain.PartyInfo
import com.dynox.crashreport.ui.components.CrashReportTestTags
import com.dynox.crashreport.ui.components.DynoxPromoCard
import com.dynox.crashreport.ui.components.SectionCard

private const val PRIVACY_URL_PL = "https://autoai-labs.com/pl/privacy/crashreport/"
private const val PRIVACY_URL_EN = "https://autoai-labs.com/privacy/crashreport/"

@Composable
fun MoreScreen(
    prefs: UserPreferences,
    isPolish: Boolean,
    isDynoxInstalled: Boolean,
    onOpenDynox: () -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onTextSizeChange: (AppTextSizeMode) -> Unit,
    onLanguageChange: (AppLanguageMode) -> Unit,
    onSaveProfile: (PartyInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val privacyUrl = if (isPolish) PRIVACY_URL_PL else PRIVACY_URL_EN

    var profName by remember(prefs.myProfile.fullName) { mutableStateOf(prefs.myProfile.fullName) }
    var profPhone by remember(prefs.myProfile.phone) { mutableStateOf(prefs.myProfile.phone) }
    var profAddress by remember(prefs.myProfile.address) { mutableStateOf(prefs.myProfile.address) }
    var profLicense by remember(prefs.myProfile.idOrLicenseNumber) { mutableStateOf(prefs.myProfile.idOrLicenseNumber) }
    var profVehicle by remember(prefs.myProfile.vehicleMakeModel) { mutableStateOf(prefs.myProfile.vehicleMakeModel) }
    var profPlate by remember(prefs.myProfile.plateNumber) { mutableStateOf(prefs.myProfile.plateNumber) }
    var profInsurer by remember(prefs.myProfile.insurerName) { mutableStateOf(prefs.myProfile.insurerName) }
    var profPolicy by remember(prefs.myProfile.policyNumber) { mutableStateOf(prefs.myProfile.policyNumber) }
    var showSavedBanner by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag(CrashReportTestTags.MORE_LIST),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Text(
                text = stringResource(R.string.more_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        }

        item(key = "profile") {
            SectionCard(title = stringResource(R.string.more_profile_title)) {
                Text(
                    text = stringResource(R.string.more_profile_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = profName,
                    onValueChange = { profName = it; showSavedBanner = false },
                    label = { Text(stringResource(R.string.stmt_full_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag(CrashReportTestTags.MORE_PROFILE_NAME),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = profPhone,
                        onValueChange = { profPhone = it; showSavedBanner = false },
                        label = { Text(stringResource(R.string.stmt_phone)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = profPlate,
                        onValueChange = { profPlate = it.uppercase(); showSavedBanner = false },
                        label = { Text(stringResource(R.string.stmt_plate)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag(CrashReportTestTags.MORE_PROFILE_PLATE),
                    )
                }
                OutlinedTextField(
                    value = profAddress,
                    onValueChange = { profAddress = it; showSavedBanner = false },
                    label = { Text(stringResource(R.string.stmt_address)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = profVehicle,
                        onValueChange = { profVehicle = it; showSavedBanner = false },
                        label = { Text(stringResource(R.string.stmt_vehicle)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = profLicense,
                        onValueChange = { profLicense = it; showSavedBanner = false },
                        label = { Text(stringResource(R.string.stmt_license)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = profInsurer,
                        onValueChange = { profInsurer = it; showSavedBanner = false },
                        label = { Text(stringResource(R.string.stmt_insurer)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = profPolicy,
                        onValueChange = { profPolicy = it; showSavedBanner = false },
                        label = { Text(stringResource(R.string.stmt_policy)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Button(
                    onClick = {
                        onSaveProfile(
                            prefs.myProfile.copy(
                                fullName = profName.trim(),
                                phone = profPhone.trim(),
                                address = profAddress.trim(),
                                idOrLicenseNumber = profLicense.trim(),
                                vehicleMakeModel = profVehicle.trim(),
                                plateNumber = profPlate.trim().uppercase(),
                                insurerName = profInsurer.trim(),
                                policyNumber = profPolicy.trim(),
                            ),
                        )
                        showSavedBanner = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(CrashReportTestTags.MORE_PROFILE_SAVE),
                ) {
                    Text(stringResource(R.string.more_profile_save), fontWeight = FontWeight.Bold)
                }
                if (showSavedBanner) {
                    Text(
                        text = stringResource(R.string.more_profile_saved),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        item(key = "appearance") {
            SectionCard(title = stringResource(R.string.more_appearance)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AppThemeMode.SYSTEM to R.string.theme_system,
                        AppThemeMode.DARK to R.string.theme_dark,
                        AppThemeMode.LIGHT to R.string.theme_light,
                    ).forEach { (m, labelRes) ->
                        FilterChip(
                            selected = prefs.themeMode == m,
                            onClick = { onThemeChange(m) },
                            label = { Text(stringResource(labelRes), maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text(stringResource(R.string.more_text_size), style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = prefs.textSizeMode == AppTextSizeMode.STANDARD,
                        onClick = { onTextSizeChange(AppTextSizeMode.STANDARD) },
                        label = { Text(stringResource(R.string.text_size_standard), maxLines = 1) },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = prefs.textSizeMode == AppTextSizeMode.LARGE,
                        onClick = { onTextSizeChange(AppTextSizeMode.LARGE) },
                        label = { Text(stringResource(R.string.text_size_large), maxLines = 1) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item(key = "language") {
            SectionCard(title = stringResource(R.string.more_language)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AppLanguageMode.SYSTEM to R.string.lang_system,
                        AppLanguageMode.PL to R.string.lang_pl,
                        AppLanguageMode.EN to R.string.lang_en,
                    ).forEach { (m, labelRes) ->
                        FilterChip(
                            selected = prefs.languageMode == m,
                            onClick = { onLanguageChange(m) },
                            label = { Text(stringResource(labelRes), maxLines = 1) },
                            modifier = Modifier.weight(1f).testTag("lang_${m.name}"),
                        )
                    }
                }
            }
        }

        item(key = "dynox_card") {
            DynoxPromoCard(
                title = stringResource(R.string.more_dynox_title),
                body = stringResource(R.string.more_dynox_body),
                isDynoxInstalled = isDynoxInstalled,
                onOpenDynox = onOpenDynox,
            )
        }

        item(key = "ecosystem") {
            SectionCard(title = stringResource(R.string.more_apps_title)) {
                DynoxEcosystemLauncher.SISTER_APPS.forEach { app ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ecosystem_app_${app.packageId}")
                            .clickable { DynoxEcosystemLauncher.openOrInstallApp(context, app.packageId) },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPolish) app.titlePl else app.titleEn,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = if (isPolish) app.subtitlePl else app.subtitleEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        item(key = "offline_info") {
            SectionCard(title = stringResource(R.string.more_offline_title)) {
                Text(
                    text = stringResource(R.string.more_offline_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { DynoxEcosystemLauncher.openUrl(context, privacyUrl) }
                        .testTag(CrashReportTestTags.MORE_PRIVACY_ROW),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.more_privacy_policy),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.more_disclaimer_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.more_disclaimer_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.more_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
