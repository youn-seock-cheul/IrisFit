package com.example.myapplication.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.BuildConfig
import com.example.myapplication.data.RemoteAppConfigManager
import com.example.myapplication.session.GuidedSessionViewModel

private fun openExternalUrl(context: android.content.Context, url: String, failMsg: String) {
    if (url.isBlank()) return
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, failMsg, Toast.LENGTH_SHORT).show()
    }
}

/**
 * Dismissible 6-language in-app remote announcement banner displayed at the top of HomeTab.
 */
@Composable
fun RemoteAnnouncementBanner(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cfg by RemoteAppConfigManager.config.collectAsState()
    val dismissedIds by RemoteAppConfigManager.dismissedIds.collectAsState()

    val banner = cfg.announcements.firstOrNull { it.style == "BANNER" && it.id !in dismissedIds }
        ?: return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp).padding(top = 2.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (banner.title.isNotBlank()) {
                    Text(
                        text = banner.title,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (banner.body.isNotBlank()) {
                    Text(
                        text = banner.body,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (banner.ctaUrl.isNotBlank()) {
                    TextButton(
                        onClick = {
                            openExternalUrl(context, banner.ctaUrl, sessionModel.tr("privacy_open_web_failed"))
                        },
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = banner.ctaLabel.ifBlank { sessionModel.tr("remote_update_now") },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            IconButton(
                onClick = { RemoteAppConfigManager.dismissAnnouncement(context, banner.id) },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = sessionModel.tr("btn_cancel"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Hosts remote operational gates (Maintenance notice, Force/Recommended Update, Modal Announcement)
 * inside MainScreen while keeping local emergency eye-rest fail-open.
 */
@Composable
fun RemoteControlGateHost(sessionModel: GuidedSessionViewModel) {
    val context = LocalContext.current
    val cfg by RemoteAppConfigManager.config.collectAsState()
    val dismissedIds by RemoteAppConfigManager.dismissedIds.collectAsState()

    var dismissedRecUpdate by rememberSaveable { mutableStateOf(false) }
    var dismissedMaintenance by rememberSaveable { mutableStateOf(false) }

    val forceUpdateNeeded = cfg.minVersionCode > 0 && BuildConfig.VERSION_CODE < cfg.minVersionCode
    val recUpdateNeeded = !forceUpdateNeeded &&
        !dismissedRecUpdate &&
        cfg.recommendedVersionCode > 0 &&
        BuildConfig.VERSION_CODE < cfg.recommendedVersionCode

    val modalAnnouncement = cfg.announcements.firstOrNull { it.style == "MODAL" && it.id !in dismissedIds }

    when {
        cfg.maintenanceMode && !dismissedMaintenance -> {
            AlertDialog(
                onDismissRequest = { dismissedMaintenance = true },
                title = {
                    AppScaledDensity {
                        Text(
                            text = sessionModel.tr("remote_maintenance_title"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }
                },
                text = {
                    AppScaledDensity {
                        Text(
                            text = cfg.maintenanceMessage.ifBlank { sessionModel.tr("remote_maintenance_title") },
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        )
                    }
                },
                confirmButton = {
                    AppScaledDensity {
                        Button(onClick = {
                            sessionModel.refreshRemoteConfig(force = true)
                            dismissedMaintenance = true
                        }) {
                            Text(sessionModel.tr("remote_maintenance_retry"), fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    AppScaledDensity {
                        TextButton(onClick = { dismissedMaintenance = true }) {
                            Text(sessionModel.tr("remote_update_later"))
                        }
                    }
                }
            )
        }

        forceUpdateNeeded -> {
            AlertDialog(
                onDismissRequest = { /* Force update requires Play Store update */ },
                properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
                title = {
                    AppScaledDensity {
                        Text(
                            text = sessionModel.tr("remote_force_update_title"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }
                },
                text = {
                    AppScaledDensity {
                        Text(
                            text = sessionModel.tr("remote_force_update_body"),
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        )
                    }
                },
                confirmButton = {
                    AppScaledDensity {
                        Button(onClick = {
                            openExternalUrl(context, cfg.playStoreUrl, sessionModel.tr("privacy_open_web_failed"))
                        }) {
                            Text(sessionModel.tr("remote_update_now"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            )
        }

        recUpdateNeeded -> {
            AlertDialog(
                onDismissRequest = { dismissedRecUpdate = true },
                title = {
                    AppScaledDensity {
                        Text(
                            text = sessionModel.tr("remote_rec_update_title"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }
                },
                text = {
                    AppScaledDensity {
                        Text(
                            text = sessionModel.tr("remote_rec_update_body"),
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        )
                    }
                },
                confirmButton = {
                    AppScaledDensity {
                        Button(onClick = {
                            dismissedRecUpdate = true
                            openExternalUrl(context, cfg.playStoreUrl, sessionModel.tr("privacy_open_web_failed"))
                        }) {
                            Text(sessionModel.tr("remote_update_now"), fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    AppScaledDensity {
                        TextButton(onClick = { dismissedRecUpdate = true }) {
                            Text(sessionModel.tr("remote_update_later"))
                        }
                    }
                }
            )
        }

        modalAnnouncement != null -> {
            AlertDialog(
                onDismissRequest = { RemoteAppConfigManager.dismissAnnouncement(context, modalAnnouncement.id) },
                title = {
                    AppScaledDensity {
                        Text(
                            text = modalAnnouncement.title.ifBlank { "IrisFit" },
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }
                },
                text = {
                    AppScaledDensity {
                        Text(
                            text = modalAnnouncement.body,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        )
                    }
                },
                confirmButton = {
                    AppScaledDensity {
                        if (modalAnnouncement.ctaUrl.isNotBlank()) {
                            Button(onClick = {
                                RemoteAppConfigManager.dismissAnnouncement(context, modalAnnouncement.id)
                                openExternalUrl(context, modalAnnouncement.ctaUrl, sessionModel.tr("privacy_open_web_failed"))
                            }) {
                                Text(
                                    text = modalAnnouncement.ctaLabel.ifBlank { sessionModel.tr("remote_update_now") },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Button(onClick = {
                                RemoteAppConfigManager.dismissAnnouncement(context, modalAnnouncement.id)
                            }) {
                                Text(sessionModel.tr("btn_confirm"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                },
                dismissButton = if (modalAnnouncement.ctaUrl.isNotBlank()) {
                    {
                        AppScaledDensity {
                            TextButton(onClick = {
                                RemoteAppConfigManager.dismissAnnouncement(context, modalAnnouncement.id)
                            }) {
                                Text(sessionModel.tr("remote_update_later"))
                            }
                        }
                    }
                } else null
            )
        }
    }
}
