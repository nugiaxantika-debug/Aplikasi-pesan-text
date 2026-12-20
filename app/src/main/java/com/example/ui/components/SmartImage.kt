package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.MediaUtils

@Composable
fun SmartImage(
    data: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallback: @Composable () -> Unit = {}
) {
    if (data.isBlank()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) { fallback() }
        return
    }

    if (data.startsWith("data:image")) {
        val imageBitmap = remember(data) {
            try {
                val bytes = MediaUtils.decodeBase64DataUrl(data)
                bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
            } catch (_: Exception) {
                null
            }
        }
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        } else {
            Box(modifier = modifier, contentAlignment = Alignment.Center) { fallback() }
        }
    } else {
        AsyncImage(
            model = data,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

@Composable
fun UserAvatar(
    name: String,
    avatarData: String,
    size: Dp = 44.dp,
    online: Boolean? = null,
    premium: Boolean = false,
    modifier: Modifier = Modifier
) {
    val initials = remember(name) {
        name.trim().split(" ").filter { it.isNotBlank() }
            .take(2).joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "L" }
    }
    val gradient = Brush.linearGradient(
        if (premium) listOf(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.primary)
        else listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f), MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f))
    )

    Box(modifier = modifier.size(size)) {
        SmartImage(
            data = avatarData,
            contentDescription = "Foto profil $name",
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape),
            fallback = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(gradient, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (initials.isNotBlank()) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF06101B)
                            )
                        )
                    } else {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White)
                    }
                }
            }
        )

        if (online == true) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.28f).coerceIn(9.dp, 14.dp))
                    .background(MaterialTheme.colorScheme.background, CircleShape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(com.example.ui.theme.LasakEmerald)
                )
            }
        }
    }
}
