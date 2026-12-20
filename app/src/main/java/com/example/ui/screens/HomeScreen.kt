package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalLasakColors

@Composable
fun HomeScreen(
    account: UserAccount,
    appConfig: AppConfig,
    liveStreams: List<LiveStream>,
    chats: List<ChatRoom>,
    unreadNotifs: Int,
    onOpenChatTab: () -> Unit,
    onOpenChat: (ChatRoom) -> Unit,
    onOpenLiveTab: () -> Unit,
    onOpenLiveStream: (LiveStream) -> Unit,
    onOpenHostStudio: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenContacts: () -> Unit
) {
    val activeLives = liveStreams.filter { it.status != "ENDED" }
    val extras = LocalLasakColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    UserAvatar(
                        name = account.displayName,
                        avatarData = account.avatarData,
                        size = 48.dp,
                        online = account.online,
                        premium = account.activePremium
                    )
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Halo, ${account.displayName}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (account.activePremium) {
                                Icon(Icons.Rounded.WorkspacePremium, contentDescription = "Premium", tint = extras.goldAccent, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            text = "@${account.username} · ${if (account.online) "Online" else "Offline"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onOpenNotifications) {
                    BadgedBox(
                        badge = {
                            if (unreadNotifs > 0) {
                                Badge { Text(if (unreadNotifs > 9) "9+" else unreadNotifs.toString()) }
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = "Notifikasi")
                    }
                }
            }
        }

        // Admin Announcement Banner if set
        if (appConfig.announcement.isNotBlank()) {
            item {
                LasakGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pengumuman LASAK CHAT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(appConfig.announcement, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        // Quick Actions Grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionTile(
                    icon = Icons.Rounded.ChatBubble,
                    label = "Obrolan",
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = onOpenChatTab,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Sensors,
                    label = "Mulai LIVE",
                    accent = extras.liveBadge,
                    onClick = onOpenHostStudio,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.GroupAdd,
                    label = "Kontak",
                    accent = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenContacts,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.WorkspacePremium,
                    label = "Premium",
                    accent = extras.goldAccent,
                    onClick = onOpenPremium,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Premium Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_premium_crown),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xE6070B14), Color(0x88070B14), Color.Transparent)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PremiumBadge()
                        Text(
                            text = if (account.activePremium) "Status Premium Aktif" else "Upgrade ke LASAK Premium",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = if (account.activePremium) "Sisa masa aktif: ${MediaUtils.formatRemainingDuration(account.premiumExpiresAtMillis)}"
                            else "Mulai Rp5.000 / 2 minggu via QRIS",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD5E1F8)
                        )
                    }
                    Button(
                        onClick = onOpenPremium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extras.goldAccent,
                            contentColor = Color(0xFF211700)
                        )
                    ) {
                        Text(if (account.activePremium) "Detail" else "Upgrade")
                    }
                }
            }
        }

        // Active LIVE Section
        item {
            SectionHeader(
                title = "Sedang LIVE Sekarang",
                actionLabel = "Lihat Semua",
                onAction = onOpenLiveTab
            )
        }

        if (activeLives.isEmpty()) {
            item {
                LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Belum ada siaran berlangsung", style = MaterialTheme.typography.titleSmall)
                            Text("Jadilah yang pertama LIVE Gratis atau LIVE LOCK!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalButton(onClick = onOpenHostStudio) { Text("LIVE") }
                    }
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(activeLives.take(6), key = { it.id }) { stream ->
                        HomeLivePreviewCard(stream = stream, onClick = { onOpenLiveStream(stream) })
                    }
                }
            }
        }

        // Recent Chats
        item {
            SectionHeader(
                title = "Obrolan Terbaru",
                actionLabel = "Buka Chat",
                onAction = onOpenChatTab
            )
        }

        if (chats.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Forum,
                    title = "Belum ada percakapan",
                    subtitle = "Mulai obrolan pribadi atau buat grup bersama teman Anda dari menu Kontak atau Obrolan.",
                    actionLabel = "Jelajahi Kontak",
                    onAction = onOpenContacts
                )
            }
        } else {
            items(chats.take(5), key = { it.id }) { chat ->
                LasakGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onOpenChat(chat) },
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        UserAvatar(
                            name = chat.title.ifBlank { "Obrolan" },
                            avatarData = "",
                            size = 44.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = chat.title.ifBlank { "Obrolan" },
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = MediaUtils.formatTime(chat.lastMessageAt?.toDate()?.time ?: 0L),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = chat.lastMessage.ifBlank { "Mulai percakapan..." },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LasakGlassCard(
        modifier = modifier,
        onClick = onClick,
        borderColor = accent.copy(alpha = 0.25f),
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(accent.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun HomeLivePreviewCard(
    stream: LiveStream,
    onClick: () -> Unit
) {
    val isLock = stream.mode == "LOCK"
    val extras = LocalLasakColors.current
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.width(230.dp).height(145.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(if (isLock) R.drawable.img_live_lock_vault else R.drawable.img_live_stage_free),
                contentDescription = stream.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(Color(0x55000000), Color(0xE6060A14)))
                    )
            )
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StatusPill(
                        label = if (isLock) "LIVE LOCK" else "GRATIS",
                        color = if (isLock) extras.goldAccent else extras.success,
                        icon = if (isLock) Icons.Rounded.Lock else Icons.Rounded.Sensors
                    )
                    StatusPill(
                        label = "${stream.viewerCount}",
                        color = Color.White,
                        icon = Icons.Rounded.Visibility
                    )
                }
                Column {
                    Text(
                        text = stream.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isLock) "${stream.hostName} · ${MediaUtils.formatRupiah(stream.lockPriceIdr)}"
                        else "${stream.hostName} · @${stream.hostUsername}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD0DBF2),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
