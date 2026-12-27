package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Аутентичный значок бренда телефона как в реальной жизни (НЕ эмодзи):
 * - Apple (настоящее надкусанное яблоко  с листочком)
 * - Samsung (королевский синий овал с логотипом)
 * - Xiaomi (фирменный оранжевый скругленный квадрат «mi»)
 * - Nokia (скандинавский темно-синий бейдж)
 * - Motorola (культовый круглый логотип с крыльями летучей мыши «M»)
 * - Sony Ericsson (культовая зелено-серебристая сфера/орб)
 * - Siemens (фирменный петролеум-тиловый бейдж)
 * - Vertu (люксовый золотой шеврон «V»)
 * - HTC (знаменитый салатово-зеленый бейдж)
 */
@Composable
fun PhoneBrandLogo(
    brand: String,
    phoneKey: String = "",
    modifier: Modifier = Modifier.size(36.dp),
    sizeDp: Dp = 36.dp
) {
    val phoneBrand = remember(brand, phoneKey) { detectPhoneBrand(brand, phoneKey) }
    val tileShape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .clip(tileShape)
            .background(Color(0x2E141C30))
            .border(1.dp, Color.White.copy(alpha = 0.18f), tileShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.72f)) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h / 2f)

            when (phoneBrand) {
                PhoneBrandType.APPLE -> drawAppleLogo(center, w, h)
                PhoneBrandType.SAMSUNG -> drawSamsungLogo(center, w, h)
                PhoneBrandType.XIAOMI -> drawXiaomiLogo(center, w, h)
                PhoneBrandType.NOKIA -> drawNokiaLogo(center, w, h)
                PhoneBrandType.MOTOROLA -> drawMotorolaLogo(center, w, h)
                PhoneBrandType.SONY_ERICSSON -> drawSonyEricssonLogo(center, w, h)
                PhoneBrandType.SIEMENS -> drawSiemensLogo(center, w, h)
                PhoneBrandType.VERTU -> drawVertuLogo(center, w, h)
                PhoneBrandType.HTC -> drawHtcLogo(center, w, h)
                PhoneBrandType.GOOGLE -> drawGoogleLogo(center, w, h)
                PhoneBrandType.BLACKBERRY -> drawBlackBerryLogo(center, w, h)
                PhoneBrandType.NOTHING -> drawNothingLogo(center, w, h)
                PhoneBrandType.ASUS_ROG -> drawAsusRogLogo(center, w, h)
                PhoneBrandType.PORSCHE_DESIGN -> drawPorscheDesignLogo(center, w, h)
                PhoneBrandType.CRYPTEX -> drawCryptexLogo(center, w, h)
                PhoneBrandType.OTHER -> drawGenericPhoneLogo(center, w, h)
            }
        }
    }
}

enum class PhoneBrandType {
    APPLE, SAMSUNG, XIAOMI, NOKIA, MOTOROLA, SONY_ERICSSON, SIEMENS, VERTU, HTC, GOOGLE,
    BLACKBERRY, NOTHING, ASUS_ROG, PORSCHE_DESIGN, CRYPTEX, OTHER
}

fun detectPhoneBrand(rawBrand: String, rawKey: String): PhoneBrandType {
    val b = rawBrand.lowercase()
    val k = rawKey.lowercase()
    return when {
        b.contains("apple") || k.contains("iphone") || k.contains("caviar") -> PhoneBrandType.APPLE
        b.contains("samsung") || k.contains("galaxy") || k.contains("note") || k.contains("samsung") -> PhoneBrandType.SAMSUNG
        b.contains("xiaomi") || b.contains("redmi") || b.contains("poco") || k.contains("xiaomi") || k.contains("mi_") -> PhoneBrandType.XIAOMI
        b.contains("nokia") || b.contains("nokla") || k.contains("nokia") || k.contains("3310") || k.contains("8800") || k.contains("n95") -> PhoneBrandType.NOKIA
        b.contains("motorola") || k.contains("moto") || k.contains("razr") || k.contains("e398") -> PhoneBrandType.MOTOROLA
        b.contains("sony") || b.contains("ericsson") || k.contains("w800") || k.contains("k750") -> PhoneBrandType.SONY_ERICSSON
        b.contains("siemens") || k.contains("c55") || k.contains("m55") || k.contains("sl45") -> PhoneBrandType.SIEMENS
        b.contains("vertu") || k.contains("signature") || k.contains("ascent") || k.contains("aster") || k.contains("metavertu") -> PhoneBrandType.VERTU
        b.contains("htc") || k.contains("one_m8") -> PhoneBrandType.HTC
        b.contains("google") || b.contains("pixel") || b.contains("nexus") || k.contains("pixel") || k.contains("nexus") -> PhoneBrandType.GOOGLE
        b.contains("blackberry") || k.contains("blackberry") -> PhoneBrandType.BLACKBERRY
        b.contains("nothing") || k.contains("nothing") -> PhoneBrandType.NOTHING
        b.contains("asus") || b.contains("rog") || k.contains("asus") || k.contains("rog") -> PhoneBrandType.ASUS_ROG
        b.contains("porsche") || k.contains("porsche") -> PhoneBrandType.PORSCHE_DESIGN
        b.contains("cryptex") || k.contains("cryptex") || k.contains("satellite") -> PhoneBrandType.CRYPTEX
        else -> PhoneBrandType.OTHER
    }
}

// ==================== VECTOR LOGO DRAWING ====================

// 1. APPLE: Authentic Apple Logo with crisp right-side bite (Path Difference) and angled leaf
private fun DrawScope.drawAppleLogo(center: Offset, w: Float, h: Float) {
    val silver = Color(0xFFF5F8FF)
    val dim = minOf(w, h)
    val s = dim * 0.86f
    val left = center.x - s * 0.50f
    val top = center.y - s * 0.44f

    // Leaf angled gracefully at top right
    val leafPath = Path().apply {
        moveTo(left + s * 0.50f, top + s * 0.21f)
        cubicTo(
            left + s * 0.49f, top + s * 0.06f,
            left + s * 0.61f, top - s * 0.03f,
            left + s * 0.72f, top - s * 0.02f
        )
        cubicTo(
            left + s * 0.72f, top + s * 0.11f,
            left + s * 0.62f, top + s * 0.21f,
            left + s * 0.50f, top + s * 0.21f
        )
        close()
    }
    drawPath(leafPath, silver)

    // Symmetric rounded Apple body
    val bodyPath = Path().apply {
        moveTo(left + s * 0.50f, top + s * 0.30f)
        // Top-left cleft to upper-left cheek
        cubicTo(
            left + s * 0.38f, top + s * 0.21f,
            left + s * 0.14f, top + s * 0.25f,
            left + s * 0.12f, top + s * 0.50f
        )
        // Left flank down to bottom-left lobe
        cubicTo(
            left + s * 0.10f, top + s * 0.77f,
            left + s * 0.27f, top + s * 1.00f,
            left + s * 0.39f, top + s * 1.00f
        )
        // Bottom dip
        cubicTo(
            left + s * 0.45f, top + s * 1.00f,
            left + s * 0.47f, top + s * 0.96f,
            left + s * 0.50f, top + s * 0.96f
        )
        cubicTo(
            left + s * 0.53f, top + s * 0.96f,
            left + s * 0.55f, top + s * 1.00f,
            left + s * 0.61f, top + s * 1.00f
        )
        // Bottom-right lobe up right flank
        cubicTo(
            left + s * 0.73f, top + s * 1.00f,
            left + s * 0.90f, top + s * 0.77f,
            left + s * 0.88f, top + s * 0.50f
        )
        // Upper-right cheek back to cleft
        cubicTo(
            left + s * 0.86f, top + s * 0.25f,
            left + s * 0.62f, top + s * 0.21f,
            left + s * 0.50f, top + s * 0.30f
        )
        close()
    }

    // Bite circle subtracted from right upper flank
    val bitePath = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                center = Offset(left + s * 0.93f, top + s * 0.51f),
                radius = s * 0.205f
            )
        )
    }

    val finalBody = Path.combine(PathOperation.Difference, bodyPath, bitePath)
    drawPath(finalBody, silver)
}

// 2. SAMSUNG: Royal Blue Oval Badge with clean Samsung typography
private fun DrawScope.drawSamsungLogo(center: Offset, w: Float, h: Float) {
    val ovalW = w * 0.94f
    val ovalH = h * 0.50f
    val blue = Color(0xFF1428A0)

    drawOval(blue, topLeft = Offset(center.x - ovalW / 2f, center.y - ovalH / 2f), size = Size(ovalW, ovalH))
    drawOval(Color(0xFF2997FF), topLeft = Offset(center.x - ovalW / 2f, center.y - ovalH / 2f), size = Size(ovalW, ovalH), style = Stroke(width = 1.5f))

    // Stylized "S" curve inside
    val sPath = Path().apply {
        moveTo(center.x + ovalW * 0.15f, center.y - ovalH * 0.22f)
        cubicTo(center.x - ovalW * 0.15f, center.y - ovalH * 0.25f, center.x - ovalW * 0.15f, center.y, center.x, center.y)
        cubicTo(center.x + ovalW * 0.15f, center.y, center.x + ovalW * 0.15f, center.y + ovalH * 0.25f, center.x - ovalW * 0.15f, center.y + ovalH * 0.22f)
    }
    drawPath(sPath, Color.White, style = Stroke(width = w * 0.07f, cap = StrokeCap.Round))
}

// 3. XIAOMI: Vibrant Orange Squircle with white "mi"
private fun DrawScope.drawXiaomiLogo(center: Offset, w: Float, h: Float) {
    val boxSize = minOf(w, h) * 0.82f
    val left = center.x - boxSize / 2f
    val top = center.y - boxSize / 2f
    val orange = Color(0xFFFF6900)

    drawRoundRect(
        color = orange,
        topLeft = Offset(left, top),
        size = Size(boxSize, boxSize),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(boxSize * 0.32f)
    )

    // White "mi" glyph: 'm' and 'i'
    val strokeW = boxSize * 0.11f
    val white = Color.White

    // 'm' arches
    val mPath = Path().apply {
        moveTo(center.x - boxSize * 0.28f, center.y + boxSize * 0.25f)
        lineTo(center.x - boxSize * 0.28f, center.y - boxSize * 0.10f)
        cubicTo(center.x - boxSize * 0.28f, center.y - boxSize * 0.28f, center.x - boxSize * 0.05f, center.y - boxSize * 0.28f, center.x - boxSize * 0.05f, center.y - boxSize * 0.10f)
        lineTo(center.x - boxSize * 0.05f, center.y + boxSize * 0.25f)
        moveTo(center.x - boxSize * 0.05f, center.y - boxSize * 0.10f)
        cubicTo(center.x - boxSize * 0.05f, center.y - boxSize * 0.28f, center.x + boxSize * 0.18f, center.y - boxSize * 0.28f, center.x + boxSize * 0.18f, center.y - boxSize * 0.10f)
        lineTo(center.x + boxSize * 0.18f, center.y + boxSize * 0.25f)
    }
    drawPath(mPath, white, style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // 'i' stem and dot
    drawLine(white, Offset(center.x + boxSize * 0.30f, center.y - boxSize * 0.08f), Offset(center.x + boxSize * 0.30f, center.y + boxSize * 0.25f), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawCircle(white, radius = strokeW * 0.55f, center = Offset(center.x + boxSize * 0.30f, center.y - boxSize * 0.22f))
}

// 4. NOKIA: Nordic Navy Badge + Geometric 'N'
private fun DrawScope.drawNokiaLogo(center: Offset, w: Float, h: Float) {
    val r = minOf(w, h) * 0.44f
    val navy = Color(0xFF124191)
    val white = Color.White
    val strokeW = w * 0.08f

    drawCircle(navy, radius = r, center = center)
    drawCircle(Color(0xFF2997FF), radius = r, center = center, style = Stroke(width = 1.5f))

    // Bold "N"
    val nPath = Path().apply {
        moveTo(center.x - r * 0.45f, center.y + r * 0.45f)
        lineTo(center.x - r * 0.45f, center.y - r * 0.45f)
        lineTo(center.x + r * 0.45f, center.y + r * 0.45f)
        lineTo(center.x + r * 0.45f, center.y - r * 0.45f)
    }
    drawPath(nPath, white, style = Stroke(width = strokeW, cap = StrokeCap.Square, join = StrokeJoin.Miter))
}

// 5. MOTOROLA: Batwing "M" emblem inside dark circle
private fun DrawScope.drawMotorolaLogo(center: Offset, w: Float, h: Float) {
    val r = minOf(w, h) * 0.45f
    val navy = Color(0xFF001435)
    val white = Color.White
    val strokeW = w * 0.075f

    drawCircle(navy, radius = r, center = center)
    drawCircle(Color(0xFF00897B), radius = r, center = center, style = Stroke(width = 1.5f))

    // Batwing "M"
    val mPath = Path().apply {
        // Left wing
        moveTo(center.x - r * 0.65f, center.y + r * 0.35f)
        cubicTo(center.x - r * 0.40f, center.y - r * 0.50f, center.x - r * 0.15f, center.y - r * 0.40f, center.x, center.y + r * 0.10f)
        // Right wing
        cubicTo(center.x + r * 0.15f, center.y - r * 0.40f, center.x + r * 0.40f, center.y - r * 0.50f, center.x + r * 0.65f, center.y + r * 0.35f)
    }
    drawPath(mPath, white, style = Stroke(width = strokeW, cap = StrokeCap.Round))
}

// 6. SONY ERICSSON: Liquid Green/Silver Split Orb
private fun DrawScope.drawSonyEricssonLogo(center: Offset, w: Float, h: Float) {
    val r = minOf(w, h) * 0.44f
    val green = Color(0xFF76FF03)
    val silver = Color(0xFFD6DBE5)

    // Silver metallic outer ring
    drawCircle(Color(0xFF1E2430), radius = r, center = center)
    drawCircle(silver, radius = r, center = center, style = Stroke(width = w * 0.08f))

    // Green dynamic inner drop
    val dropPath = Path().apply {
        moveTo(center.x, center.y - r * 0.55f)
        cubicTo(center.x + r * 0.65f, center.y - r * 0.20f, center.x + r * 0.40f, center.y + r * 0.60f, center.x, center.y + r * 0.35f)
        cubicTo(center.x - r * 0.40f, center.y + r * 0.60f, center.x - r * 0.65f, center.y - r * 0.20f, center.x, center.y - r * 0.55f)
        close()
    }
    drawPath(dropPath, green)
    drawCircle(Color.White.copy(alpha = 0.8f), radius = r * 0.18f, center = Offset(center.x - r * 0.12f, center.y - r * 0.15f))
}

// 7. SIEMENS: Petrol Cyan Badge + "S"
private fun DrawScope.drawSiemensLogo(center: Offset, w: Float, h: Float) {
    val r = minOf(w, h) * 0.44f
    val teal = Color(0xFF00646E)
    val white = Color.White
    val strokeW = w * 0.08f

    drawCircle(teal, radius = r, center = center)
    drawCircle(Color(0xFF00B0B9), radius = r, center = center, style = Stroke(width = 1.5f))

    // "S"
    val sPath = Path().apply {
        moveTo(center.x + r * 0.35f, center.y - r * 0.30f)
        cubicTo(center.x - r * 0.35f, center.y - r * 0.40f, center.x - r * 0.35f, center.y, center.x, center.y)
        cubicTo(center.x + r * 0.35f, center.y, center.x + r * 0.35f, center.y + r * 0.40f, center.x - r * 0.35f, center.y + r * 0.30f)
    }
    drawPath(sPath, white, style = Stroke(width = strokeW, cap = StrokeCap.Round))
}

// 8. VERTU: Luxury Gold V-Chevron Crest
private fun DrawScope.drawVertuLogo(center: Offset, w: Float, h: Float) {
    val gold = Color(0xFFFFD700)
    val dark = Color(0xFF101218)
    val r = minOf(w, h) * 0.45f

    drawCircle(dark, radius = r, center = center)
    drawCircle(gold, radius = r, center = center, style = Stroke(width = w * 0.07f))

    // Sharp "V" chevron
    val vPath = Path().apply {
        moveTo(center.x - r * 0.55f, center.y - r * 0.40f)
        lineTo(center.x, center.y + r * 0.45f)
        lineTo(center.x + r * 0.55f, center.y - r * 0.40f)
        lineTo(center.x + r * 0.35f, center.y - r * 0.40f)
        lineTo(center.x, center.y + r * 0.15f)
        lineTo(center.x - r * 0.35f, center.y - r * 0.40f)
        close()
    }
    drawPath(vPath, gold)
}

// 9. HTC: Green typography badge
private fun DrawScope.drawHtcLogo(center: Offset, w: Float, h: Float) {
    val green = Color(0xFF7CB342)
    val r = minOf(w, h) * 0.44f

    drawCircle(Color(0xFF141A24), radius = r, center = center)
    drawCircle(green, radius = r, center = center, style = Stroke(width = 2f))

    // "h"
    drawLine(green, Offset(center.x - r * 0.40f, center.y - r * 0.45f), Offset(center.x - r * 0.40f, center.y + r * 0.40f), strokeWidth = 3f)
    drawArc(green, startAngle = 180f, sweepAngle = 180f, useCenter = false,
        topLeft = Offset(center.x - r * 0.40f, center.y - r * 0.15f), size = Size(r * 0.45f, r * 0.45f), style = Stroke(width = 3f))
}

// 10. GOOGLE: 4-color 'G'
private fun DrawScope.drawGoogleLogo(center: Offset, w: Float, h: Float) {
    val r = minOf(w, h) * 0.42f
    val strokeW = w * 0.10f

    // Blue, Green, Yellow, Red arcs
    drawArc(Color(0xFF4285F4), startAngle = 315f, sweepAngle = 90f, useCenter = false,
        topLeft = Offset(center.x - r, center.y - r), size = Size(r * 2, r * 2), style = Stroke(width = strokeW))
    drawArc(Color(0xFF34A853), startAngle = 45f, sweepAngle = 90f, useCenter = false,
        topLeft = Offset(center.x - r, center.y - r), size = Size(r * 2, r * 2), style = Stroke(width = strokeW))
    drawArc(Color(0xFFFBBC05), startAngle = 135f, sweepAngle = 90f, useCenter = false,
        topLeft = Offset(center.x - r, center.y - r), size = Size(r * 2, r * 2), style = Stroke(width = strokeW))
    drawArc(Color(0xFFEA4335), startAngle = 225f, sweepAngle = 90f, useCenter = false,
        topLeft = Offset(center.x - r, center.y - r), size = Size(r * 2, r * 2), style = Stroke(width = strokeW))
    // Horizontal crossbar
    drawLine(Color(0xFF4285F4), center, Offset(center.x + r, center.y), strokeWidth = strokeW)
}

// 11. BLACKBERRY: Classic 7-Dot Berry Matrix Badge
private fun DrawScope.drawBlackBerryLogo(center: Offset, w: Float, h: Float) {
    val r = minOf(w, h) * 0.44f
    val dotR = r * 0.14f
    drawCircle(Color(0xFF141820), radius = r, center = center)
    drawCircle(Color(0xFFB0BEC5), radius = r, center = center, style = Stroke(width = 1.5f))
    val dots = listOf(
        Offset(center.x - r * 0.34f, center.y - r * 0.28f),
        Offset(center.x - r * 0.02f, center.y - r * 0.28f),
        Offset(center.x - r * 0.34f, center.y),
        Offset(center.x + r * 0.02f, center.y),
        Offset(center.x + r * 0.36f, center.y - r * 0.14f),
        Offset(center.x - r * 0.34f, center.y + r * 0.28f),
        Offset(center.x + r * 0.02f, center.y + r * 0.28f)
    )
    dots.forEach { pos ->
        drawCircle(Color(0xFFF5F7FA), radius = dotR, center = pos)
    }
}

// 12. NOTHING: Minimalist Glyph Dot-Matrix Ring + Red Accent Dot
private fun DrawScope.drawNothingLogo(center: Offset, w: Float, h: Float) {
    val r = minOf(w, h) * 0.42f
    drawCircle(Color(0xFF181A20), radius = r, center = center)
    drawCircle(Color.White.copy(alpha = 0.85f), radius = r, center = center, style = Stroke(width = w * 0.06f))
    drawCircle(Color(0xFFE53935), radius = r * 0.18f, center = Offset(center.x + r * 0.36f, center.y - r * 0.36f))
    drawCircle(Color.White, radius = r * 0.12f, center = Offset(center.x - r * 0.24f, center.y))
    drawCircle(Color.White, radius = r * 0.12f, center = Offset(center.x + r * 0.20f, center.y + r * 0.16f))
}

// 13. ASUS ROG: Sleek Crimson Crest
private fun DrawScope.drawAsusRogLogo(center: Offset, w: Float, h: Float) {
    val r = minOf(w, h) * 0.44f
    val crimson = Color(0xFFFF1744)
    drawCircle(Color(0xFF121016), radius = r, center = center)
    val eyePath = Path().apply {
        moveTo(center.x - r * 0.65f, center.y + r * 0.15f)
        lineTo(center.x - r * 0.15f, center.y - r * 0.45f)
        lineTo(center.x + r * 0.65f, center.y - r * 0.15f)
        lineTo(center.x + r * 0.15f, center.y + r * 0.45f)
        close()
    }
    drawPath(eyePath, crimson, style = Stroke(width = w * 0.08f, join = StrokeJoin.Round))
    drawCircle(crimson, radius = r * 0.16f, center = center)
}

// 14. PORSCHE DESIGN: Gold & Crimson Motorsport Shield
private fun DrawScope.drawPorscheDesignLogo(center: Offset, w: Float, h: Float) {
    val sw = w * 0.66f
    val sh = h * 0.78f
    val shield = Path().apply {
        moveTo(center.x - sw / 2f, center.y - sh * 0.44f)
        lineTo(center.x + sw / 2f, center.y - sh * 0.44f)
        lineTo(center.x + sw * 0.44f, center.y + sh * 0.10f)
        lineTo(center.x, center.y + sh * 0.50f)
        lineTo(center.x - sw * 0.44f, center.y + sh * 0.10f)
        close()
    }
    drawPath(shield, Color(0xFFD4AF37))
    drawPath(shield, Color(0xFF141414), style = Stroke(width = w * 0.05f))
    drawLine(Color(0xFFB71C1C), Offset(center.x - sw * 0.30f, center.y - sh * 0.15f), Offset(center.x + sw * 0.30f, center.y + sh * 0.15f), strokeWidth = w * 0.08f)
}

// 15. CRYPTEX: Encrypted Satellite Hexagon Emblem
private fun DrawScope.drawCryptexLogo(center: Offset, w: Float, h: Float) {
    val r = minOf(w, h) * 0.44f
    val cyan = Color(0xFF00E5FF)
    drawCircle(Color(0xFF0B1622), radius = r, center = center)
    drawCircle(cyan, radius = r, center = center, style = Stroke(width = w * 0.06f))
    drawCircle(Color(0xFFFFD700), radius = r * 0.46f, center = center, style = Stroke(width = w * 0.05f))
    drawCircle(cyan, radius = r * 0.16f, center = center)
}

// Fallback: Sleek Liquid Glass Smartphone Icon (used when no phone is equipped yet)
private fun DrawScope.drawGenericPhoneLogo(center: Offset, w: Float, h: Float) {
    val pw = w * 0.56f
    val ph = h * 0.86f
    val left = center.x - pw / 2f
    val top = center.y - ph / 2f
    val corner = androidx.compose.ui.geometry.CornerRadius(pw * 0.24f)
    val frameColor = Color(0xFFEAF2FF)
    val accentCyan = Color(0xFF64B5FF)

    // Soft glass screen glow
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(
                accentCyan.copy(alpha = 0.26f),
                Color.White.copy(alpha = 0.08f)
            )
        ),
        topLeft = Offset(left, top),
        size = Size(pw, ph),
        cornerRadius = corner
    )
    // Crisp chassis outline
    drawRoundRect(
        color = frameColor,
        topLeft = Offset(left, top),
        size = Size(pw, ph),
        cornerRadius = corner,
        style = Stroke(width = (minOf(w, h) * 0.085f).coerceAtLeast(2.2f))
    )
    // Top speaker / dynamic pill
    val pillW = pw * 0.36f
    drawLine(
        color = frameColor.copy(alpha = 0.9f),
        start = Offset(center.x - pillW / 2f, top + ph * 0.16f),
        end = Offset(center.x + pillW / 2f, top + ph * 0.16f),
        strokeWidth = (minOf(w, h) * 0.07f).coerceAtLeast(2f),
        cap = StrokeCap.Round
    )
    // Bottom home indicator bar
    val barW = pw * 0.40f
    drawLine(
        color = accentCyan,
        start = Offset(center.x - barW / 2f, top + ph * 0.84f),
        end = Offset(center.x + barW / 2f, top + ph * 0.84f),
        strokeWidth = (minOf(w, h) * 0.07f).coerceAtLeast(2f),
        cap = StrokeCap.Round
    )
}
