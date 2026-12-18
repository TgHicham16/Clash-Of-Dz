package com.example.ui.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Castle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahCobalt
import com.example.ui.theme.CasbahDeepNavy
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.HeritageGold
import com.example.ui.theme.LightningViolet
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Renders either the player's Photo-Picker profile image (compressed Base64 thumbnail)
 * or one of 6 Clash of DZ Algerian heritage commander avatars.
 */
@Composable
fun PlayerAvatarView(
    avatarKey: String,
    customAvatarBase64: String,
    contentDescription: String,
    size: Dp = 72.dp,
    borderColor: Color = HeritageGold,
    borderWidth: Dp = 2.5.dp,
    modifier: Modifier = Modifier
) {
    val decodedPhoto: ImageBitmap? = remember(customAvatarBase64) {
        if (customAvatarBase64.isBlank()) {
            null
        } else {
            runCatching {
                val bytes = Base64.decode(customAvatarBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        }
    }

    val shapeMod = modifier
        .size(size)
        .clip(CircleShape)
        .border(borderWidth, borderColor, CircleShape)

    when {
        decodedPhoto != null -> {
            Image(
                bitmap = decodedPhoto,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = shapeMod
            )
        }
        avatarKey == "commander" || avatarKey.isBlank() -> {
            Image(
                painter = painterResource(id = R.drawable.img_commander_avatar_1797541493708),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = shapeMod
            )
        }
        else -> {
            val (colors, icon) = when (avatarKey) {
                "casbah_guard" -> listOf(CasbahCobalt, CasbahDeepNavy) to Icons.Rounded.Castle
                "atlas_eagle" -> listOf(AtlasEmerald, Color(0xFF0A4732)) to Icons.Rounded.Shield
                "sahara_knight" -> listOf(HeritageGold, Color(0xFF8C5310)) to Icons.Rounded.LocalFireDepartment
                "constantine_sage" -> listOf(LightningViolet, Color(0xFF2D1E5F)) to Icons.Rounded.AutoAwesome
                else -> listOf(FrostCyan, Color(0xFF0D445E)) to Icons.Rounded.Pets
            }
            Box(
                modifier = shapeMod.background(Brush.linearGradient(colors)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.52f)
                )
            }
        }
    }
}

/**
 * Zero-permission Android Photo Picker helper: center-crops and compresses the chosen image
 * to a crisp 144x144 JPEG Base64 string (<= 38 KB) safe for cloud profile syncing.
 */
fun encodePickedPhotoToBase64(context: Context, uri: Uri): String? = runCatching {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

    var sampleSize = 1
    while ((bounds.outWidth / sampleSize) > 512 && (bounds.outHeight / sampleSize) > 512) {
        sampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val rawBitmap = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, decodeOpts)
    } ?: return@runCatching null

    val side = min(rawBitmap.width, rawBitmap.height)
    val xOffset = (rawBitmap.width - side) / 2
    val yOffset = (rawBitmap.height - side) / 2
    val square = Bitmap.createBitmap(rawBitmap, xOffset, yOffset, side, side)
    val scaled = Bitmap.createScaledBitmap(square, 144, 144, true)
    if (square !== rawBitmap) square.recycle()
    rawBitmap.recycle()

    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 76, out)
    scaled.recycle()

    val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    if (encoded.length <= 44_000) encoded else null
}.getOrNull()
