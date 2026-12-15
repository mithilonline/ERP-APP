package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SyncLogEntity
import com.example.data.remote.FrappeUserSession
import com.example.ui.components.SectionLabel
import com.example.ui.components.verticalScrollbar
import com.example.ui.theme.AmberOchre
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BurntRust
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PrimarySlateInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryCharcoalInk
import com.example.ui.theme.StatusConfirmedBg
import com.example.ui.theme.StatusConfirmedEmerald
import com.example.ui.theme.StatusCancelledBg
import com.example.ui.theme.StatusCancelledCrimson
import com.example.ui.theme.StatusPendingAmber
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.TerracottaError
import com.example.ui.theme.WarmApricotWash
import com.example.ui.viewmodel.SyncPanelState
import com.example.ui.viewmodel.UpiSettingsState
import com.example.util.Formatters

@Composable
fun ErpSyncScreen(
    syncState: SyncPanelState,
    activeSession: FrappeUserSession?,
    upiSettings: UpiSettingsState,
    isLoggingOut: Boolean,
    isOnline: Boolean,
    catalogCount: Int,
    queuedOrderCount: Int,
    syncLogs: List<SyncLogEntity>,
    onTestConnection: () -> Unit,
    onRunFullSync: () -> Unit,
    onSyncCatalog: () -> Unit,
    onOpenUpiQr: () -> Unit,
    onRequestLogout: () -> Unit,
    onClearSyncLogs: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScrollbar(listState),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Frappe ERPNext & Account",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            // Frappe Account & Logout Card
            if (activeSession != null) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = WarmApricotWash,
                                        border = BorderStroke(1.dp, BlazeOrange.copy(alpha = 0.45f)),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.AccountCircle,
                                                contentDescription = null,
                                                tint = BlazeOrange,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeSession.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PrimarySlateInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = activeSession.userId,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = SecondaryCharcoalInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = StatusConfirmedBg
                                ) {
                                    Text(
                                        text = "Frappe Auth",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusConfirmedEmerald,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onRequestLogout,
                                enabled = !isLoggingOut,
                                border = BorderStroke(1.dp, StatusCancelledCrimson.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = StatusCancelledBg.copy(alpha = 0.55f),
                                    contentColor = StatusCancelledCrimson
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("sync_screen_logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = stringResource(R.string.cd_logout),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isLoggingOut) "Signing out…" else "Log Out / Switch Frappe User",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // UPI Payment VPA & QR Quick Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = WarmApricotWash,
                                border = BorderStroke(1.dp, BlazeOrange.copy(alpha = 0.45f)),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.QrCode2,
                                        contentDescription = null,
                                        tint = BlazeOrange,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "UPI Payment QR",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PrimarySlateInk
                                )
                                Text(
                                    text = if (upiSettings.isConfigured) {
                                        upiSettings.vpa
                                    } else {
                                        "Tap to set your receiving UPI VPA"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = if (upiSettings.isConfigured) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily
                                    ),
                                    color = SecondaryCharcoalInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onOpenUpiQr,
                            border = BorderStroke(1.dp, BlazeOrange),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = WarmApricotWash,
                                contentColor = BurntRust
                            ),
                            modifier = Modifier.testTag("sync_screen_upi_qr_button")
                        ) {
                            Text(if (upiSettings.isConfigured) "Show QR" else "Set VPA")
                        }
                    }
                }
            }

            // Connection Status Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (syncState.isConfigured && isOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                    contentDescription = null,
                                    tint = if (syncState.isConfigured && isOnline) EmeraldPrimary else AmberOchre
                                )
                                Text(
                                    text = when {
                                        !syncState.isConfigured -> "Secrets Required"
                                        !isOnline -> "Offline Mode"
                                        else -> "Backend Connected"
                                    },
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (syncState.isConfigured && isOnline) {
                                    StatusConfirmedBg
                                } else {
                                    StatusPendingBg
                                }
                            ) {
                                Text(
                                    text = when {
                                        !syncState.isConfigured -> "Local Queue"
                                        !isOnline -> "No Internet"
                                        else -> "HTTPS Active"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (syncState.isConfigured && isOnline) {
                                        StatusConfirmedEmerald
                                    } else {
                                        StatusPendingAmber
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        InfoRow(label = "ERPNext Host", value = syncState.displayHost)
                        InfoRow(label = "Company", value = syncState.companyName)
                        InfoRow(label = "Synced Catalog Items", value = "$catalogCount items")
                        InfoRow(label = "Queued Orders", value = "$queuedOrderCount pending")
                        if (!syncState.connectedUser.isNullOrBlank()) {
                            InfoRow(label = "Authenticated User", value = syncState.connectedUser)
                        }

                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Authenticated via Frappe session auth over HTTPS. Session tokens are encrypted on this device and redacted from network logs.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!syncState.statusMessage.isNullOrBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (syncState.isLastActionError) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = syncState.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (syncState.isLastActionError) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Sync Action Controls
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onRunFullSync,
                        enabled = !syncState.isSyncingNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("sync_all_orders_button")
                    ) {
                        if (syncState.isSyncingNow) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Synchronizing with ERPNext…")
                        } else {
                            Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sync Queued Orders & Payment Status")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onTestConnection,
                            enabled = !syncState.isTestingConnection,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("test_connection_button")
                        ) {
                            Icon(Icons.Filled.WifiFind, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (syncState.isTestingConnection) "Testing…" else "Test Auth")
                        }

                        OutlinedButton(
                            onClick = onSyncCatalog,
                            enabled = !syncState.isSyncingNow,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sync_catalog_button")
                        ) {
                            Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync Items")
                        }
                    }
                }
            }

            // Sync Activity Log
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel("Recent Sync Activity")
                    if (syncLogs.isNotEmpty()) {
                        TextButton(
                            onClick = onClearSyncLogs,
                            modifier = Modifier.testTag("clear_sync_logs_button")
                        ) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelLarge,
                                color = BlazeOrange
                            )
                        }
                    }
                }
            }

            if (syncLogs.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = "No ERPNext sync events yet. Test your connection or book a sales order to view live sync logs here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(syncLogs, key = { it.id }) { log ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (log.isSuccess) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = if (log.isSuccess) EmeraldPrimary else TerracottaError,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = log.action, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = Formatters.formatDateTime(log.timestamp),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = log.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
