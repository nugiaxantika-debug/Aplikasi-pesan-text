package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.LasakGlassCard
import com.example.ui.theme.LocalLasakColors
import kotlinx.coroutines.launch

@Composable
fun NotificationsScreen(
    notifications: List<NotificationItem>,
    lasakRepo: LasakRepository,
    onNotificationTap: (NotificationItem) -> Unit
) {
    val scope = rememberCoroutineScope()
    val unread = notifications.count { !it.read }
    val extras = LocalLasakColors.current

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (unread > 0) "$unread notifikasi belum dibaca" else "Semua sudah terbaca",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (unread > 0) {
                TextButton(onClick = { scope.launch { lasakRepo.markAllNotificationsRead(notifications) } }) {
                    Text("Tandai Semua Dibaca")
                }
            }
        }

        if (notifications.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.NotificationsNone,
                title = "Belum ada notifikasi",
                subtitle = "Pesan masuk, panggilan, pengikut baru, siaran LIVE, dan status pembayaran akan tampil real-time di sini."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(notifications, key = { it.id }) { item ->
                    val (icon, tint) = when (item.type) {
                        "MESSAGE" -> Icons.Rounded.Chat to MaterialTheme.colorScheme.primary
                        "CALL" -> Icons.Rounded.Call to extras.success
                        "FOLLOW" -> Icons.Rounded.PersonAdd to MaterialTheme.colorScheme.secondary
                        "LIVE_START" -> Icons.Rounded.Sensors to extras.liveBadge
                        "LIVE_LOCK_REQUEST" -> Icons.Rounded.LockOpen to extras.goldAccent
                        "PAYMENT_VERIFIED" -> Icons.Rounded.Verified to extras.success
                        "PREMIUM" -> Icons.Rounded.WorkspacePremium to extras.goldAccent
                        "APPEAL", "ACCOUNT_STATUS" -> Icons.Rounded.Shield to MaterialTheme.colorScheme.error
                        else -> Icons.Rounded.Info to MaterialTheme.colorScheme.primary
                    }
                    LasakGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            if (!item.read) scope.launch { lasakRepo.markNotificationRead(item.id) }
                            onNotificationTap(item)
                        },
                        borderColor = if (!item.read) tint.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                        containerColor = if (!item.read) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier.size(40.dp).background(tint.copy(alpha = 0.16f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (!item.read) FontWeight.Bold else FontWeight.Medium),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = MediaUtils.formatTime(item.createdAt?.toDate()?.time ?: 0L),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(item.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!item.read) {
                                Box(modifier = Modifier.padding(top = 6.dp).size(8.dp).background(tint, CircleShape))
                            }
                        }
                    }
                }
            }
        }
    }
}
