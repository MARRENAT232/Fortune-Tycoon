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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.example.utils.GameData

/**
 * Иконка / значок автомобиля строго как в оригинале (реальные логотипы брендов).
 * Выполнен с высококачественной векторной графикой Canvas вместо текстовых эмодзи:
 * BMW, Mercedes-Benz, Audi, Porsche, Lada, Ferrari, Lamborghini, Rolls-Royce,
 * Bugatti, Toyota, Lexus, McLaren, Ford/Mustang, Nissan/GT-R, Subaru, Kia,
 * Hyundai, Volkswagen, Renault, Dodge, Chevrolet, Bentley, Koenigsegg.
 */
@Composable
fun CarBrandLogo(
    carKey: String,
    modifier: Modifier = Modifier.size(36.dp),
    sizeDp: Dp = 36.dp
) {
    val brand = remember(carKey) { detectCarBrand(carKey) }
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

            when (brand) {
                CarBrand.BMW -> drawBmwLogo(center, w, h)
                CarBrand.MERCEDES -> drawMercedesLogo(center, w, h)
                CarBrand.AUDI -> drawAudiLogo(center, w, h)
                CarBrand.PORSCHE -> drawPorscheLogo(center, w, h)
                CarBrand.LADA -> drawLadaLogo(center, w, h)
                CarBrand.TOYOTA -> drawToyotaLogo(center, w, h)
                CarBrand.LEXUS -> drawLexusLogo(center, w, h)
                CarBrand.FERRARI -> drawFerrariLogo(center, w, h)
                CarBrand.LAMBORGHINI -> drawLamborghiniLogo(center, w, h)
                CarBrand.ROLLS_ROYCE -> drawRollsRoyceLogo(center, w, h)
                CarBrand.BUGATTI -> drawBugattiLogo(center, w, h)
                CarBrand.MCLAREN -> drawMclarenLogo(center, w, h)
                CarBrand.KOENIGSEGG -> drawKoenigseggLogo(center, w, h)
                CarBrand.NISSAN -> drawNissanLogo(center, w, h)
                CarBrand.SUBARU -> drawSubaruLogo(center, w, h)
                CarBrand.FORD -> drawFordLogo(center, w, h)
                CarBrand.CHEVROLET -> drawChevroletLogo(center, w, h)
                CarBrand.DODGE -> drawDodgeLogo(center, w, h)
                CarBrand.KIA -> drawKiaLogo(center, w, h)
                CarBrand.HYUNDAI -> drawHyundaiLogo(center, w, h)
                CarBrand.RENAULT -> drawRenaultLogo(center, w, h)
                CarBrand.VOLKSWAGEN -> drawVolkswagenLogo(center, w, h)
                CarBrand.ASTON_MARTIN -> drawAstonMartinLogo(center, w, h)
                CarBrand.BENTLEY -> drawBentleyLogo(center, w, h)
                CarBrand.PAGANI -> drawPaganiLogo(center, w, h)
                CarBrand.OTHER -> drawGenericCarLogo(center, w, h)
            }
        }
    }
}

enum class CarBrand {
    BMW, MERCEDES, AUDI, PORSCHE, LADA, TOYOTA, LEXUS, FERRARI,
    LAMBORGHINI, ROLLS_ROYCE, BUGATTI, MCLAREN, KOENIGSEGG,
    NISSAN, SUBARU, FORD, CHEVROLET, DODGE, KIA, HYUNDAI,
    RENAULT, VOLKSWAGEN, ASTON_MARTIN, BENTLEY, PAGANI, OTHER
}

fun detectCarBrand(rawKey: String): CarBrand {
    val k = rawKey.lowercase()
    val tokens = k.split("_", "-").toSet()
    return when {
        k.startsWith("bmw") || k.startsWith("bavaria") || "bmw" in tokens || "m3" in tokens || "m4" in tokens || "m5" in tokens || "m8" in tokens || "x5m" in tokens || "x6m" in tokens || "e34" in tokens -> CarBrand.BMW
        k.startsWith("mercedes") || k.startsWith("mercedas") || k.startsWith("maybach") || "mercedes" in tokens || "maybach" in tokens || "amg" in tokens || "g63" in tokens || "c63" in tokens || "cls63" in tokens || "s680" in tokens || "w213" in tokens || "w223" in tokens -> CarBrand.MERCEDES
        k.startsWith("audi") || k.startsWith("aura") || "audi" in tokens || "rs6" in tokens || "rs7" in tokens || "r8" in tokens || "tt" in tokens -> CarBrand.AUDI
        k.startsWith("porsche") || k.startsWith("porsha") || k.startsWith("summer_cabrio") || "porsche" in tokens || "911" in tokens || "taycan" in tokens || "cayenne" in tokens || "panamera" in tokens || "gt3" in tokens || "918" in tokens -> CarBrand.PORSCHE
        k.startsWith("lada") || k.startsWith("zhiguli") || "lada" in tokens || "zhiguli" in tokens || "granta" in tokens || "vesta" in tokens || "niva" in tokens || "priora" in tokens || "2107" in tokens || "2114" in tokens -> CarBrand.LADA
        k.startsWith("toyota") || k.startsWith("toyora") || "toyota" in tokens || "camry" in tokens || "mark" in tokens || "supra" in tokens || "chaser" in tokens || "lc300" in tokens || "land_cruiser" in k -> CarBrand.TOYOTA
        k.startsWith("lexus") || "lexus" in tokens || "es" in tokens || "lx" in tokens || "lx600" in tokens || "lc500" in tokens -> CarBrand.LEXUS
        k.startsWith("ferrari") || k.startsWith("ferruccio") || "ferrari" in tokens || "sf90" in tokens || "laferrari" in tokens || "pista" in tokens || "812" in tokens || "roma" in tokens || "f8" in tokens -> CarBrand.FERRARI
        k.startsWith("lamborghini") || k.startsWith("lambor") || "lamborghini" in tokens || "urus" in tokens || "aventa" in tokens || "huracan" in tokens || "revuelto" in tokens -> CarBrand.LAMBORGHINI
        k.startsWith("rolls") || k.startsWith("royal") || "rolls" in tokens || "cullinan" in tokens || "phantom" in tokens || "ghost" in tokens || "spectre" in tokens -> CarBrand.ROLLS_ROYCE
        k.startsWith("bugatti") || k.startsWith("bugatello") || k.startsWith("hyper_bugatti") || "bugatti" in tokens || "chiron" in tokens || "bolide" in tokens || "veyron" in tokens || "tourbillon" in tokens -> CarBrand.BUGATTI
        k.startsWith("mclaren") || "mclaren" in tokens || "p1" in tokens || "720s" in tokens || "750s" in tokens || "senna" in tokens || "artura" in tokens -> CarBrand.MCLAREN
        k.startsWith("koenigsegg") || "koenigsegg" in tokens || "jesko" in tokens || "agera" in tokens || "regera" in tokens || "gemera" in tokens -> CarBrand.KOENIGSEGG
        k.startsWith("nissan") || "nissan" in tokens || "gtr" in tokens || "gt-r" in k || "skyline" in tokens || "r34" in tokens || "370z" in tokens -> CarBrand.NISSAN
        k.startsWith("subaru") || "subaru" in tokens || "wrx" in tokens || "sti" in tokens || "brz" in tokens -> CarBrand.SUBARU
        k.startsWith("ford") || "ford" in tokens || "mustang" in tokens || "shelby" in tokens || "gt40" in tokens || "raptor" in tokens -> CarBrand.FORD
        k.startsWith("chevrolet") || "chevrolet" in tokens || "camaro" in tokens || "corvette" in tokens -> CarBrand.CHEVROLET
        k.startsWith("dodge") || "dodge" in tokens || "challenger" in tokens || "charger" in tokens || "hellcat" in tokens || "viper" in tokens -> CarBrand.DODGE
        k.startsWith("kia") || "kia" in tokens || "rio" in tokens || "k5" in tokens || "stinger" in tokens -> CarBrand.KIA
        k.startsWith("hyundai") || "hyundai" in tokens || "solaris" in tokens || "sonata" in tokens || "elantra" in tokens -> CarBrand.HYUNDAI
        k.startsWith("renault") || "renault" in tokens || "logan" in tokens || "megane" in tokens -> CarBrand.RENAULT
        k.startsWith("volkswagen") || "volkswagen" in tokens || "polo" in tokens || "golf" in tokens || "passat" in tokens || "touareg" in tokens -> CarBrand.VOLKSWAGEN
        k.startsWith("aston") || "aston" in tokens || "vantage" in tokens || "dbs" in tokens || "valkyrie" in tokens -> CarBrand.ASTON_MARTIN
        k.startsWith("bentley") || "bentley" in tokens || "continental" in tokens || "bentayga" in tokens || "mulsanne" in tokens || "flying" in tokens -> CarBrand.BENTLEY
        k.startsWith("pagani") || "pagani" in tokens || "huayra" in tokens || "zonda" in tokens || "utopia" in tokens -> CarBrand.PAGANI
        else -> CarBrand.OTHER
    }
}

// ==================== VECTOR LOGO DRAWING FUNCTIONS ====================

// 1. BMW: Bavarian Roundel (Outer black ring, silver rim, alternating blue/white quadrants)
private fun DrawScope.drawBmwLogo(center: Offset, w: Float, h: Float) {
    val r = minOf(w, h) / 2f
    // Outer black ring with silver rim
    drawCircle(Color(0xFF0F1218), radius = r, center = center)
    drawCircle(Color(0xFFD6D9E0), radius = r, center = center, style = Stroke(width = r * 0.12f))
    drawCircle(Color(0xFF8E939E), radius = r * 0.65f, center = center, style = Stroke(width = r * 0.06f))

    // Inner 4 quadrants
    val innerR = r * 0.62f
    val bavarianBlue = Color(0xFF0066B1)
    val white = Color(0xFFFFFFFF)

    // Top-left: White
    drawArc(white, startAngle = 180f, sweepAngle = 90f, useCenter = true,
        topLeft = Offset(center.x - innerR, center.y - innerR), size = Size(innerR * 2, innerR * 2))
    // Top-right: Blue
    drawArc(bavarianBlue, startAngle = 270f, sweepAngle = 90f, useCenter = true,
        topLeft = Offset(center.x - innerR, center.y - innerR), size = Size(innerR * 2, innerR * 2))
    // Bottom-right: White
    drawArc(white, startAngle = 0f, sweepAngle = 90f, useCenter = true,
        topLeft = Offset(center.x - innerR, center.y - innerR), size = Size(innerR * 2, innerR * 2))
    // Bottom-left: Blue
    drawArc(bavarianBlue, startAngle = 90f, sweepAngle = 90f, useCenter = true,
        topLeft = Offset(center.x - innerR, center.y - innerR), size = Size(innerR * 2, innerR * 2))
}

// 2. Mercedes-Benz: 3-Pointed Star inside silver circular ring
private fun DrawScope.drawMercedesLogo(center: Offset, w: Float, h: Float) {
    val r = minOf(w, h) / 2f
    // Outer silver ring
    drawCircle(Color(0xFFD8DDE6), radius = r, center = center, style = Stroke(width = r * 0.14f))

    // 3 points of star
    val starR = r * 0.88f
    val angles = listOf(270.0, 30.0, 150.0) // 12 o'clock, 4 o'clock, 8 o'clock
    for (deg in angles) {
        val rad = Math.toRadians(deg)
        val end = Offset((center.x + starR * Math.cos(rad)).toFloat(), (center.y + starR * Math.sin(rad)).toFloat())
        drawLine(Color(0xFFECEFF5), start = center, end = end, strokeWidth = r * 0.15f, cap = StrokeCap.Round)
    }
    // Star center hub
    drawCircle(Color(0xFFF0F4FA), radius = r * 0.16f, center = center)
}

// 3. Audi: Four Interlocking Rings
private fun DrawScope.drawAudiLogo(center: Offset, w: Float, h: Float) {
    val ringR = w * 0.19f
    val strokeW = w * 0.055f
    val spacing = ringR * 1.35f
    val startX = center.x - (spacing * 1.5f)
    val ringColor = Color(0xFFDCE1EB)

    for (i in 0..3) {
        val cx = startX + i * spacing
        drawCircle(
            color = ringColor,
            radius = ringR,
            center = Offset(cx, center.y),
            style = Stroke(width = strokeW)
        )
    }
}

// 4. Porsche: Stuttgart Crest Shield (Gold shield, black horse, red/black bands)
private fun DrawScope.drawPorscheLogo(center: Offset, w: Float, h: Float) {
    val shieldW = w * 0.72f
    val shieldH = h * 0.92f
    val left = center.x - shieldW / 2f
    val top = center.y - shieldH / 2f

    val path = Path().apply {
        moveTo(left, top)
        lineTo(left + shieldW, top)
        lineTo(left + shieldW, top + shieldH * 0.65f)
        cubicTo(
            left + shieldW, top + shieldH * 0.85f,
            center.x, top + shieldH,
            center.x, top + shieldH
        )
        cubicTo(
            center.x, top + shieldH,
            left, top + shieldH * 0.85f,
            left, top + shieldH * 0.65f
        )
        close()
    }
    // Gold base
    drawPath(path, Brush.verticalGradient(listOf(Color(0xFFFFD54F), Color(0xFFC69214))))
    // Red quarters
    drawRect(Color(0xFFD32F2F), topLeft = Offset(left + shieldW * 0.08f, top + shieldH * 0.15f), size = Size(shieldW * 0.38f, shieldH * 0.32f))
    drawRect(Color(0xFFD32F2F), topLeft = Offset(center.x + shieldW * 0.04f, top + shieldH * 0.48f), size = Size(shieldW * 0.38f, shieldH * 0.30f))
    // Central crest (Stuttgart horse silhouette)
    drawOval(Color(0xFF1E2128), topLeft = Offset(center.x - shieldW * 0.16f, center.y - shieldH * 0.20f), size = Size(shieldW * 0.32f, shieldH * 0.40f))
    drawCircle(Color(0xFFFFD54F), radius = shieldW * 0.07f, center = Offset(center.x, center.y - shieldH * 0.05f))
}

// 5. Lada / VAZ: The authentic Russian Sailing Ship / Boat (Ладья в овале)
private fun DrawScope.drawLadaLogo(center: Offset, w: Float, h: Float) {
    val ovalW = w * 0.90f
    val ovalH = h * 0.72f
    val ovalTopLeft = Offset(center.x - ovalW / 2f, center.y - ovalH / 2f)

    // Deep blue background oval with silver border
    drawOval(Color(0xFF0F3268), topLeft = ovalTopLeft, size = Size(ovalW, ovalH))
    drawOval(Color(0xFFD8DDE6), topLeft = ovalTopLeft, size = Size(ovalW, ovalH), style = Stroke(width = w * 0.07f))

    // Sail (Ладья): Stylized silver sailboat
    val boatPath = Path().apply {
        // Hull
        moveTo(center.x - ovalW * 0.30f, center.y + ovalH * 0.20f)
        cubicTo(
            center.x - ovalW * 0.15f, center.y + ovalH * 0.32f,
            center.x + ovalW * 0.15f, center.y + ovalH * 0.32f,
            center.x + ovalW * 0.30f, center.y + ovalH * 0.20f
        )
        lineTo(center.x + ovalW * 0.22f, center.y + ovalH * 0.12f)
        cubicTo(
            center.x + ovalW * 0.10f, center.y + ovalH * 0.18f,
            center.x - ovalW * 0.10f, center.y + ovalH * 0.18f,
            center.x - ovalW * 0.22f, center.y + ovalH * 0.12f
        )
        close()

        // Billowing Sail
        moveTo(center.x - ovalW * 0.10f, center.y + ovalH * 0.08f)
        cubicTo(
            center.x - ovalW * 0.22f, center.y - ovalH * 0.12f,
            center.x - ovalW * 0.05f, center.y - ovalH * 0.32f,
            center.x + ovalW * 0.02f, center.y - ovalH * 0.35f
        )
        cubicTo(
            center.x + ovalW * 0.06f, center.y - ovalH * 0.12f,
            center.x + ovalW * 0.18f, center.y + ovalH * 0.02f,
            center.x + ovalW * 0.10f, center.y + ovalH * 0.08f
        )
        close()
    }
    drawPath(boatPath, Color(0xFFF0F4FA))
}

// 6. Toyota: 3 Overlapping Ovals forming T
private fun DrawScope.drawToyotaLogo(center: Offset, w: Float, h: Float) {
    val outerW = w * 0.92f
    val outerH = h * 0.65f
    val silver = Color(0xFFD6DBE5)
    val strokeW = w * 0.07f

    // Outer oval
    drawOval(silver, topLeft = Offset(center.x - outerW / 2f, center.y - outerH / 2f), size = Size(outerW, outerH), style = Stroke(width = strokeW))
    // Vertical inner oval
    drawOval(silver, topLeft = Offset(center.x - outerW * 0.16f, center.y - outerH * 0.44f), size = Size(outerW * 0.32f, outerH * 0.88f), style = Stroke(width = strokeW * 0.9f))
    // Horizontal top inner oval
    drawOval(silver, topLeft = Offset(center.x - outerW * 0.34f, center.y - outerH * 0.36f), size = Size(outerW * 0.68f, outerH * 0.36f), style = Stroke(width = strokeW * 0.9f))
}

// 7. Lexus: Sharp Italic "L" inside Oval
private fun DrawScope.drawLexusLogo(center: Offset, w: Float, h: Float) {
    val ovalW = w * 0.90f
    val ovalH = h * 0.68f
    val silver = Color(0xFFD6DBE5)
    val strokeW = w * 0.07f

    drawOval(silver, topLeft = Offset(center.x - ovalW / 2f, center.y - ovalH / 2f), size = Size(ovalW, ovalH), style = Stroke(width = strokeW))

    // Italic "L"
    val lPath = Path().apply {
        moveTo(center.x + ovalW * 0.18f, center.y - ovalH * 0.32f)
        lineTo(center.x - ovalW * 0.14f, center.y + ovalH * 0.20f)
        lineTo(center.x + ovalW * 0.24f, center.y + ovalH * 0.20f)
    }
    drawPath(lPath, silver, style = Stroke(width = strokeW * 1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

// 8. Ferrari: Yellow Crest Shield + Prancing Horse + Italian Tricolore
private fun DrawScope.drawFerrariLogo(center: Offset, w: Float, h: Float) {
    val sw = w * 0.65f
    val sh = h * 0.92f
    val left = center.x - sw / 2f
    val top = center.y - sh / 2f

    // Yellow shield base
    drawRect(Color(0xFFFFEA00), topLeft = Offset(left, top), size = Size(sw, sh * 0.72f))
    val tipPath = Path().apply {
        moveTo(left, top + sh * 0.72f)
        lineTo(left + sw, top + sh * 0.72f)
        lineTo(center.x, top + sh)
        close()
    }
    drawPath(tipPath, Color(0xFFFFEA00))

    // Italian Tricolore top band: Green, White, Red
    val bandH = sh * 0.10f
    val bandW = sw / 3f
    drawRect(Color(0xFF009246), topLeft = Offset(left, top), size = Size(bandW, bandH))
    drawRect(Color(0xFFFFFFFF), topLeft = Offset(left + bandW, top), size = Size(bandW, bandH))
    drawRect(Color(0xFFCE2B37), topLeft = Offset(left + bandW * 2, top), size = Size(bandW, bandH))

    // Black Prancing Horse Silhouette
    val horsePath = Path().apply {
        moveTo(center.x + sw * 0.08f, top + sh * 0.28f)
        lineTo(center.x - sw * 0.08f, top + sh * 0.40f)
        lineTo(center.x - sw * 0.18f, top + sh * 0.32f)
        lineTo(center.x - sw * 0.12f, top + sh * 0.52f)
        lineTo(center.x - sw * 0.22f, top + sh * 0.68f)
        lineTo(center.x - sw * 0.04f, top + sh * 0.62f)
        lineTo(center.x + sw * 0.10f, top + sh * 0.76f)
        lineTo(center.x + sw * 0.12f, top + sh * 0.55f)
        lineTo(center.x + sw * 0.22f, top + sh * 0.42f)
        close()
    }
    drawPath(horsePath, Color(0xFF15181E))
}

// 9. Lamborghini: Black Shield + Gold Bull
private fun DrawScope.drawLamborghiniLogo(center: Offset, w: Float, h: Float) {
    val sw = w * 0.70f
    val sh = h * 0.90f
    val left = center.x - sw / 2f
    val top = center.y - sh / 2f

    val shieldPath = Path().apply {
        moveTo(left, top)
        lineTo(left + sw, top)
        lineTo(left + sw, top + sh * 0.65f)
        lineTo(center.x, top + sh)
        lineTo(left, top + sh * 0.65f)
        close()
    }
    drawPath(shieldPath, Color(0xFF0F1218))
    drawPath(shieldPath, Color(0xFFFFD700), style = Stroke(width = w * 0.06f))

    // Gold Bull silhouette
    val bullPath = Path().apply {
        moveTo(center.x - sw * 0.25f, center.y + sh * 0.08f)
        lineTo(center.x - sw * 0.12f, center.y - sh * 0.14f)
        lineTo(center.x + sw * 0.16f, center.y - sh * 0.08f)
        lineTo(center.x + sw * 0.28f, center.y + sh * 0.12f)
        lineTo(center.x + sw * 0.10f, center.y + sh * 0.18f)
        lineTo(center.x - sw * 0.05f, center.y + sh * 0.12f)
        close()
    }
    drawPath(bullPath, Color(0xFFFFD700))
}

// 10. Rolls-Royce: Double "RR" Monogram in Silver Plaque
private fun DrawScope.drawRollsRoyceLogo(center: Offset, w: Float, h: Float) {
    val sw = w * 0.62f
    val sh = h * 0.88f
    val left = center.x - sw / 2f
    val top = center.y - sh / 2f

    // Navy/Black plaque with silver border
    drawRect(Color(0xFF0C1220), topLeft = Offset(left, top), size = Size(sw, sh))
    drawRect(Color(0xFFD6DBE5), topLeft = Offset(left, top), size = Size(sw, sh), style = Stroke(width = w * 0.06f))

    // Double R
    val silver = Color(0xFFECEFF5)
    val rStroke = w * 0.065f

    // R1 (Left)
    drawLine(silver, Offset(center.x - sw * 0.20f, top + sh * 0.25f), Offset(center.x - sw * 0.20f, top + sh * 0.75f), strokeWidth = rStroke)
    drawArc(silver, startAngle = 270f, sweepAngle = 180f, useCenter = false,
        topLeft = Offset(center.x - sw * 0.20f, top + sh * 0.25f), size = Size(sw * 0.28f, sh * 0.25f), style = Stroke(width = rStroke))
    drawLine(silver, Offset(center.x - sw * 0.06f, top + sh * 0.50f), Offset(center.x + sw * 0.02f, top + sh * 0.75f), strokeWidth = rStroke)

    // R2 (Right overlapping)
    drawLine(silver, Offset(center.x + sw * 0.04f, top + sh * 0.35f), Offset(center.x + sw * 0.04f, top + sh * 0.75f), strokeWidth = rStroke)
    drawArc(silver, startAngle = 270f, sweepAngle = 180f, useCenter = false,
        topLeft = Offset(center.x + sw * 0.04f, top + sh * 0.35f), size = Size(sw * 0.26f, sh * 0.22f), style = Stroke(width = rStroke))
    drawLine(silver, Offset(center.x + sw * 0.17f, top + sh * 0.57f), Offset(center.x + sw * 0.25f, top + sh * 0.75f), strokeWidth = rStroke)
}

// 11. Bugatti: Red Oval with Ettore Bugatti "EB" Monogram
private fun DrawScope.drawBugattiLogo(center: Offset, w: Float, h: Float) {
    val ovalW = w * 0.92f
    val ovalH = h * 0.62f
    val left = center.x - ovalW / 2f
    val top = center.y - ovalH / 2f

    // Red oval with silver border
    drawOval(Color(0xFFD32F2F), topLeft = Offset(left, top), size = Size(ovalW, ovalH))
    drawOval(Color(0xFFD6DBE5), topLeft = Offset(left, top), size = Size(ovalW, ovalH), style = Stroke(width = w * 0.06f))

    // "EB" Stylized White Monogram
    val white = Color.White
    val strokeW = w * 0.06f
    // Back-to-back E and B
    drawLine(white, Offset(center.x, top + ovalH * 0.20f), Offset(center.x, top + ovalH * 0.80f), strokeWidth = strokeW)
    // E horizontal lines
    drawLine(white, Offset(center.x, top + ovalH * 0.22f), Offset(center.x - ovalW * 0.22f, top + ovalH * 0.22f), strokeWidth = strokeW)
    drawLine(white, Offset(center.x, top + ovalH * 0.50f), Offset(center.x - ovalW * 0.16f, top + ovalH * 0.50f), strokeWidth = strokeW)
    drawLine(white, Offset(center.x, top + ovalH * 0.78f), Offset(center.x - ovalW * 0.22f, top + ovalH * 0.78f), strokeWidth = strokeW)
    // B loops
    drawArc(white, startAngle = 270f, sweepAngle = 180f, useCenter = false,
        topLeft = Offset(center.x, top + ovalH * 0.20f), size = Size(ovalW * 0.26f, ovalH * 0.32f), style = Stroke(width = strokeW))
    drawArc(white, startAngle = 270f, sweepAngle = 180f, useCenter = false,
        topLeft = Offset(center.x, top + ovalH * 0.48f), size = Size(ovalW * 0.28f, ovalH * 0.32f), style = Stroke(width = strokeW))
}

// 12. McLaren: Papaya Orange / Silver Speedmark Crescent
private fun DrawScope.drawMclarenLogo(center: Offset, w: Float, h: Float) {
    val crescentPath = Path().apply {
        moveTo(center.x - w * 0.38f, center.y + h * 0.15f)
        cubicTo(
            center.x - w * 0.10f, center.y - h * 0.30f,
            center.x + w * 0.25f, center.y - h * 0.25f,
            center.x + w * 0.40f, center.y - h * 0.05f
        )
        cubicTo(
            center.x + w * 0.20f, center.y - h * 0.10f,
            center.x - w * 0.05f, center.y - h * 0.12f,
            center.x - w * 0.25f, center.y + h * 0.18f
        )
        close()
    }
    drawPath(crescentPath, Color(0xFFFF5722)) // McLaren Papaya
}

// 13. Koenigsegg: Swedish Rhombic Shield Crest
private fun DrawScope.drawKoenigseggLogo(center: Offset, w: Float, h: Float) {
    val sw = w * 0.70f
    val sh = h * 0.88f
    val left = center.x - sw / 2f
    val top = center.y - sh / 2f

    val shieldPath = Path().apply {
        moveTo(left, top)
        lineTo(left + sw, top)
        lineTo(left + sw, top + sh * 0.60f)
        lineTo(center.x, top + sh)
        lineTo(left, top + sh * 0.60f)
        close()
    }
    drawPath(shieldPath, Color(0xFF003882)) // Swedish Navy
    drawPath(shieldPath, Color(0xFFFFD54F), style = Stroke(width = w * 0.06f)) // Gold border

    // Rhombic gold grid
    drawLine(Color(0xFFFFD54F), Offset(left + sw * 0.2f, top + sh * 0.2f), Offset(left + sw * 0.8f, top + sh * 0.6f), strokeWidth = 2f)
    drawLine(Color(0xFFFFD54F), Offset(left + sw * 0.8f, top + sh * 0.2f), Offset(left + sw * 0.2f, top + sh * 0.6f), strokeWidth = 2f)
}

// 14. Nissan: Red Sun Circle with Silver Bar (or GT-R)
private fun DrawScope.drawNissanLogo(center: Offset, w: Float, h: Float) {
    val r = minOf(w, h) * 0.42f
    // Chrome Ring
    drawCircle(Color(0xFFD6DBE5), radius = r, center = center, style = Stroke(width = w * 0.08f))
    // Red Inner Bar / Sun
    drawCircle(Color(0xFFC62828), radius = r * 0.58f, center = center)
    // Horizontal Bar
    drawRect(Color(0xFFD6DBE5), topLeft = Offset(center.x - r * 1.15f, center.y - r * 0.22f), size = Size(r * 2.3f, r * 0.44f))
}

// 15. Subaru: Blue Oval + 6 Silver Stars
private fun DrawScope.drawSubaruLogo(center: Offset, w: Float, h: Float) {
    val ovalW = w * 0.90f
    val ovalH = h * 0.62f
    val left = center.x - ovalW / 2f
    val top = center.y - ovalH / 2f

    drawOval(Color(0xFF0D47A1), topLeft = Offset(left, top), size = Size(ovalW, ovalH))
    drawOval(Color(0xFFD6DBE5), topLeft = Offset(left, top), size = Size(ovalW, ovalH), style = Stroke(width = w * 0.06f))

    // 6 Stars (Pleiades)
    val starColor = Color(0xFFF0F4FA)
    drawCircle(starColor, radius = w * 0.08f, center = Offset(center.x - ovalW * 0.14f, center.y - ovalH * 0.08f)) // Big star
    drawCircle(starColor, radius = w * 0.045f, center = Offset(center.x + ovalW * 0.12f, center.y - ovalH * 0.18f))
    drawCircle(starColor, radius = w * 0.045f, center = Offset(center.x + ovalW * 0.24f, center.y - ovalH * 0.06f))
    drawCircle(starColor, radius = w * 0.045f, center = Offset(center.x + ovalW * 0.18f, center.y + ovalH * 0.12f))
    drawCircle(starColor, radius = w * 0.045f, center = Offset(center.x + ovalW * 0.06f, center.y + ovalH * 0.22f))
    drawCircle(starColor, radius = w * 0.040f, center = Offset(center.x - ovalW * 0.06f, center.y + ovalH * 0.16f))
}

// 16. Ford / Mustang: Galloping Pony or Blue Oval
private fun DrawScope.drawFordLogo(center: Offset, w: Float, h: Float) {
    val ovalW = w * 0.92f
    val ovalH = h * 0.58f
    val left = center.x - ovalW / 2f
    val top = center.y - ovalH / 2f

    drawOval(Color(0xFF1565C0), topLeft = Offset(left, top), size = Size(ovalW, ovalH))
    drawOval(Color(0xFFE3F2FD), topLeft = Offset(left, top), size = Size(ovalW, ovalH), style = Stroke(width = w * 0.06f))

    // Script shape inside
    val scriptPath = Path().apply {
        moveTo(center.x - ovalW * 0.25f, center.y + ovalH * 0.10f)
        cubicTo(center.x - ovalW * 0.15f, center.y - ovalH * 0.25f, center.x, center.y - ovalH * 0.25f, center.x + ovalW * 0.20f, center.y)
    }
    drawPath(scriptPath, Color.White, style = Stroke(width = w * 0.07f, cap = StrokeCap.Round))
}

// 17. Chevrolet: Gold Bowtie with Silver Edge
private fun DrawScope.drawChevroletLogo(center: Offset, w: Float, h: Float) {
    val bowW = w * 0.88f
    val bowH = h * 0.48f
    val left = center.x - bowW / 2f
    val top = center.y - bowH / 2f

    // Horizontal bar
    val path = Path().apply {
        moveTo(left, top + bowH * 0.22f)
        lineTo(left + bowW, top + bowH * 0.22f)
        lineTo(left + bowW * 0.92f, top + bowH * 0.78f)
        lineTo(left - bowW * 0.08f, top + bowH * 0.78f)
        close()
    }
    // Vertical cross
    val crossPath = Path().apply {
        moveTo(center.x - bowW * 0.18f, top - bowH * 0.20f)
        lineTo(center.x + bowW * 0.24f, top - bowH * 0.20f)
        lineTo(center.x + bowW * 0.16f, top + bowH * 1.20f)
        lineTo(center.x - bowW * 0.26f, top + bowH * 1.20f)
        close()
    }
    drawPath(path, Color(0xFFFFB300))
    drawPath(crossPath, Color(0xFFFFD54F))
    drawPath(path, Color(0xFFD6DBE5), style = Stroke(width = w * 0.04f))
    drawPath(crossPath, Color(0xFFD6DBE5), style = Stroke(width = w * 0.04f))
}

// 18. Dodge: Twin Red Slanted Stripes
private fun DrawScope.drawDodgeLogo(center: Offset, w: Float, h: Float) {
    val stripeW = w * 0.16f
    val stripeH = h * 0.70f
    val red = Color(0xFFD32F2F)

    // Stripe 1
    val path1 = Path().apply {
        moveTo(center.x - w * 0.18f, center.y - stripeH / 2f)
        lineTo(center.x - w * 0.02f, center.y - stripeH / 2f)
        lineTo(center.x - w * 0.18f, center.y + stripeH / 2f)
        lineTo(center.x - w * 0.34f, center.y + stripeH / 2f)
        close()
    }
    // Stripe 2
    val path2 = Path().apply {
        moveTo(center.x + w * 0.06f, center.y - stripeH / 2f)
        lineTo(center.x + w * 0.22f, center.y - stripeH / 2f)
        lineTo(center.x + w * 0.06f, center.y + stripeH / 2f)
        lineTo(center.x - w * 0.10f, center.y + stripeH / 2f)
        close()
    }
    drawPath(path1, red)
    drawPath(path2, red)
}

// 19. Kia: Connected Modern Typography Logo
private fun DrawScope.drawKiaLogo(center: Offset, w: Float, h: Float) {
    val strokeW = w * 0.08f
    val silver = Color(0xFFECEFF5)
    val kw = w * 0.78f
    val kh = h * 0.40f
    val top = center.y - kh / 2f
    val left = center.x - kw / 2f

    // Connected KIA lines
    val kiaPath = Path().apply {
        moveTo(left, top + kh)
        lineTo(left, top)
        lineTo(left + kw * 0.32f, top + kh)
        lineTo(left + kw * 0.65f, top)
        lineTo(left + kw * 0.65f, top + kh)
        lineTo(left + kw, top)
        lineTo(left + kw, top + kh)
    }
    drawPath(kiaPath, silver, style = Stroke(width = strokeW, cap = StrokeCap.Square, join = StrokeJoin.Miter))
}

// 20. Hyundai: Slanted Oval + Italic "H"
private fun DrawScope.drawHyundaiLogo(center: Offset, w: Float, h: Float) {
    val ovalW = w * 0.90f
    val ovalH = h * 0.65f
    val silver = Color(0xFFD6DBE5)
    val strokeW = w * 0.07f

    drawOval(silver, topLeft = Offset(center.x - ovalW / 2f, center.y - ovalH / 2f), size = Size(ovalW, ovalH), style = Stroke(width = strokeW))

    // Slanted "H"
    val hPath = Path().apply {
        // Left stroke
        moveTo(center.x - ovalW * 0.20f, center.y - ovalH * 0.30f)
        lineTo(center.x - ovalW * 0.28f, center.y + ovalH * 0.30f)
        // Right stroke
        moveTo(center.x + ovalW * 0.28f, center.y - ovalH * 0.30f)
        lineTo(center.x + ovalW * 0.20f, center.y + ovalH * 0.30f)
        // Crossbar
        moveTo(center.x - ovalW * 0.24f, center.y)
        lineTo(center.x + ovalW * 0.24f, center.y)
    }
    drawPath(hPath, silver, style = Stroke(width = strokeW * 1.1f, cap = StrokeCap.Round))
}

// 21. Renault: Silver Diamond / Lozenge
private fun DrawScope.drawRenaultLogo(center: Offset, w: Float, h: Float) {
    val dw = w * 0.62f
    val dh = h * 0.90f
    val silver = Color(0xFFD6DBE5)
    val strokeW = w * 0.08f

    val diamondPath = Path().apply {
        moveTo(center.x, center.y - dh / 2f)
        lineTo(center.x + dw / 2f, center.y)
        lineTo(center.x, center.y + dh / 2f)
        lineTo(center.x - dw / 2f, center.y)
        close()
    }
    drawPath(diamondPath, silver, style = Stroke(width = strokeW, join = StrokeJoin.Miter))
}

// 22. Volkswagen: Stacked V and W in Circle
private fun DrawScope.drawVolkswagenLogo(center: Offset, w: Float, h: Float) {
    val r = minOf(w, h) * 0.45f
    val silver = Color(0xFFECEFF5)
    val blue = Color(0xFF0D234A)
    val strokeW = w * 0.07f

    drawCircle(blue, radius = r, center = center)
    drawCircle(silver, radius = r, center = center, style = Stroke(width = strokeW))

    // V (top)
    val vPath = Path().apply {
        moveTo(center.x - r * 0.50f, center.y - r * 0.50f)
        lineTo(center.x, center.y - r * 0.05f)
        lineTo(center.x + r * 0.50f, center.y - r * 0.50f)
    }
    drawPath(vPath, silver, style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round))

    // W (bottom)
    val wPath = Path().apply {
        moveTo(center.x - r * 0.65f, center.y)
        lineTo(center.x - r * 0.30f, center.y + r * 0.65f)
        lineTo(center.x, center.y + r * 0.15f)
        lineTo(center.x + r * 0.30f, center.y + r * 0.65f)
        lineTo(center.x + r * 0.65f, center.y)
    }
    drawPath(wPath, silver, style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round))
}

// 23. Aston Martin: Spread Silver Wings
private fun DrawScope.drawAstonMartinLogo(center: Offset, w: Float, h: Float) {
    val silver = Color(0xFFD6DBE5)
    val wingPath = Path().apply {
        moveTo(center.x - w * 0.45f, center.y)
        cubicTo(center.x - w * 0.20f, center.y - h * 0.25f, center.x + w * 0.20f, center.y - h * 0.25f, center.x + w * 0.45f, center.y)
        lineTo(center.x + w * 0.25f, center.y + h * 0.15f)
        lineTo(center.x, center.y + h * 0.05f)
        lineTo(center.x - w * 0.25f, center.y + h * 0.15f)
        close()
    }
    drawPath(wingPath, silver)
    drawCircle(Color(0xFF0F3268), radius = w * 0.12f, center = center)
}

// 24. Bentley: Winged "B"
private fun DrawScope.drawBentleyLogo(center: Offset, w: Float, h: Float) {
    val silver = Color(0xFFD6DBE5)
    drawOval(silver, topLeft = Offset(center.x - w * 0.45f, center.y - h * 0.15f), size = Size(w * 0.90f, h * 0.30f))
    drawCircle(Color(0xFF0F1218), radius = w * 0.16f, center = center)
    // "B" in center
    drawCircle(silver, radius = w * 0.07f, center = Offset(center.x, center.y - h * 0.05f))
    drawCircle(silver, radius = w * 0.08f, center = Offset(center.x, center.y + h * 0.05f))
}

// 25. Pagani: Ellipse Badge
private fun DrawScope.drawPaganiLogo(center: Offset, w: Float, h: Float) {
    val silver = Color(0xFFD6DBE5)
    drawOval(Color(0xFF1E2430), topLeft = Offset(center.x - w * 0.45f, center.y - h * 0.22f), size = Size(w * 0.90f, h * 0.44f))
    drawOval(silver, topLeft = Offset(center.x - w * 0.45f, center.y - h * 0.22f), size = Size(w * 0.90f, h * 0.44f), style = Stroke(width = 2f))
    drawLine(silver, Offset(center.x - w * 0.25f, center.y), Offset(center.x + w * 0.25f, center.y), strokeWidth = 3f)
}

// Fallback: Elegant Silver Silhouette
private fun DrawScope.drawGenericCarLogo(center: Offset, w: Float, h: Float) {
    drawCircle(Color(0xFF64B5FF), radius = w * 0.25f, center = center, style = Stroke(width = 3f))
}
