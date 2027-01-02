package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ThemePreference
import com.example.ui.components.HisabCard
import com.example.ui.theme.HisabThemeExtras
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.FamilySyncUiState
import com.example.ui.viewmodel.HisabUiState
import com.example.util.DateUtils
import com.example.util.InrFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupSettingsScreen(
    state: HisabUiState,
    syncState: FamilySyncUiState,
    onSignInGoogle: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onCreateFamily: () -> Unit,
    onJoinFamily: (String) -> Unit,
    onSyncNow: () -> Unit,
    onLeaveFamily: () -> Unit,
    onFamilyCodeCopied: () -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onEditBudget: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onLoadSample: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = HisabThemeExtras.colors
    val monthsCovered = state.allExpenses.map { DateUtils.yearMonthOf(it.dateIso) }.distinct().size
    val lifetimeSpend = state.allExpenses.sumOf { it.amount }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Family Cloud Sync Card (Top of Backup screen)
        item {
            FamilyCloudSyncCard(
                syncState = syncState,
                onSignInGoogle = onSignInGoogle,
                onSignOutGoogle = onSignOutGoogle,
                onCreateFamily = onCreateFamily,
                onJoinFamily = onJoinFamily,
                onSyncNow = onSyncNow,
                onLeaveFamily = onLeaveFamily,
                onFamilyCodeCopied = onFamilyCodeCopied
            )
        }

        // Local Storage Summary Banner
        item {
            HisabCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(extras.emeraldSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Private On-Device Ledger",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Auto-saved locally with zero-loss SQLite storage",
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.mutedText
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VaultStat(
                            label = "Entries",
                            value = state.allExpenses.size.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        VaultStat(
                            label = "Months",
                            value = monthsCovered.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        VaultStat(
                            label = "Total",
                            value = InrFormatter.formatCompact(lifetimeSpend),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Appearance
        item {
            HisabCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeChoicePill(
                            label = "Light",
                            icon = Icons.Rounded.LightMode,
                            selected = state.themePreference == ThemePreference.LIGHT,
                            onClick = { onSelectTheme(ThemePreference.LIGHT) },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeChoicePill(
                            label = "Dark",
                            icon = Icons.Rounded.DarkMode,
                            selected = state.themePreference == ThemePreference.DARK,
                            onClick = { onSelectTheme(ThemePreference.DARK) },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeChoicePill(
                            label = "System",
                            icon = Icons.Rounded.PhoneAndroid,
                            selected = state.themePreference == ThemePreference.SYSTEM,
                            onClick = { onSelectTheme(ThemePreference.SYSTEM) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Monthly Budget
        item {
            HisabCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(extras.subtleSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Budget • ${DateUtils.formatShortMonthYear(state.selectedYearMonth)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = extras.mutedText
                            )
                            Text(
                                text = InrFormatter.format(state.monthBudget, showDecimalsIfNeeded = false),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold).tabular(),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = onEditBudget,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("settings_edit_budget_button")
                    ) {
                        Text("Edit")
                    }
                }
            }
        }

        // Export & Restore
        item {
            HisabCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Backup & Export",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Save an Excel-ready CSV report or a full JSON backup to keep your hisab safe across devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.mutedText
                    )

                    Button(
                        onClick = onExportCsv,
                        enabled = state.hasAnyExpenses,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("export_csv_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_export_csv))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onExportJson,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("export_json_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("JSON Backup", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onRestoreJson,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("restore_json_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Demo Data & Danger Zone
        item {
            HisabCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Data Management",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    FilledTonalButton(
                        onClick = onLoadSample,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("settings_load_sample_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_load_sample))
                    }

                    HorizontalDivider(color = extras.cardBorder)

                    OutlinedButton(
                        onClick = onClearAll,
                        enabled = state.hasAnyExpenses,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = extras.danger
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (state.hasAnyExpenses) extras.danger.copy(alpha = 0.45f) else extras.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("clear_all_data_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_clear_all))
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val extras = HisabThemeExtras.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = extras.subtleSurface.copy(alpha = if (extras.isDark) 0.55f else 0.8f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = extras.mutedText
            )
        }
    }
}

@Composable
private fun ThemeChoicePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = HisabThemeExtras.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else extras.subtleSurface.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else extras.cardBorder
        ),
        modifier = modifier
            .height(54.dp)
            .testTag("theme_option_${label.lowercase()}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else extras.mutedText,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun FamilyCloudSyncCard(
    syncState: FamilySyncUiState,
    onSignInGoogle: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onCreateFamily: () -> Unit,
    onJoinFamily: (String) -> Unit,
    onSyncNow: () -> Unit,
    onLeaveFamily: () -> Unit,
    onFamilyCodeCopied: () -> Unit
) {
    val extras = HisabThemeExtras.colors
    val clipboard = LocalClipboardManager.current
    var joinInput by remember { mutableStateOf("") }

    val formattedLastSync = remember(syncState.lastSyncedAt) {
        val ts = syncState.lastSyncedAt ?: return@remember "Never synced yet"
        val fmt = SimpleDateFormat("d MMM, h:mm a", Locale.ENGLISH)
        "Last synced: ${fmt.format(Date(ts))}"
    }

    HisabCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(extras.emeraldSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Family Cloud Sync",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Sync expenses across 2 phones using Firebase",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.mutedText
                    )
                }
            }

            if (!syncState.isSignedIn) {
                Button(
                    onClick = onSignInGoogle,
                    enabled = !syncState.isAuthBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (syncState.isAuthBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Sign in with Google", fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                // Signed-in email + Sign Out row
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extras.subtleSurface.copy(alpha = if (extras.isDark) 0.6f else 0.85f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Signed in",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.mutedText
                            )
                            Text(
                                text = syncState.userEmail ?: "Google Account",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = onSignOutGoogle,
                            enabled = !syncState.isAuthBusy && !syncState.isSyncBusy,
                            modifier = Modifier.testTag("google_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Logout,
                                contentDescription = "Sign out",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sign Out")
                        }
                    }
                }

                if (syncState.familyId.isNullOrBlank()) {
                    // Create or Join Family
                    Button(
                        onClick = onCreateFamily,
                        enabled = !syncState.isSyncBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("create_family_button")
                    ) {
                        if (syncState.isSyncBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.GroupAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Create Family")
                        }
                    }

                    HorizontalDivider(color = extras.cardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = joinInput,
                            onValueChange = { joinInput = it.uppercase() },
                            label = { Text("Family ID") },
                            placeholder = { Text("e.g., A7K9P2QX") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("join_family_input")
                        )
                        FilledTonalButton(
                            onClick = { onJoinFamily(joinInput) },
                            enabled = !syncState.isSyncBusy && joinInput.trim().length >= 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("join_family_button")
                        ) {
                            Text("Join")
                        }
                    }
                } else {
                    // Joined family: display code + copy + Sync Now + last synced timestamp
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = extras.emeraldSoft,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "FAMILY ID",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.emeraldStrong
                                )
                                Text(
                                    text = syncState.familyId,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(syncState.familyId))
                                    onFamilyCodeCopied()
                                },
                                modifier = Modifier.testTag("copy_family_id_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy Family ID",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onSyncNow,
                        enabled = !syncState.isSyncBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("sync_now_button")
                    ) {
                        if (syncState.isSyncBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Syncing…")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sync Now", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formattedLastSync,
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = extras.mutedText
                        )
                        TextButton(
                            onClick = onLeaveFamily,
                            enabled = !syncState.isSyncBusy,
                            modifier = Modifier.testTag("leave_family_button")
                        ) {
                            Text("Switch Family", color = extras.mutedText)
                        }
                    }
                }
            }

            if (!syncState.statusMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (syncState.isError) extras.dangerSoft else extras.emeraldSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = syncState.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (syncState.isError) extras.danger else extras.emeraldStrong,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
