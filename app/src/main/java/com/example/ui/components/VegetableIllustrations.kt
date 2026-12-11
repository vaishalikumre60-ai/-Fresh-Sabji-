package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun VegetableIllustration(
    imageKey: String,
    modifier: Modifier = Modifier,
) {
    val backdropColor = when (imageKey) {
        "tomato", "carrot" -> Color(0xFFFFF1EC)
        "brinjal", "onion" -> Color(0xFFF6EFFB)
        "potato", "ginger", "garlic", "pumpkin" -> Color(0xFFFFF8E8)
        "lemon" -> Color(0xFFFFFDE7)
        else -> Color(0xFFEAF7ED)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color.White, backdropColor)
                )
            )
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (imageKey) {
                "potato" -> drawPotato()
                "onion" -> drawOnion()
                "tomato" -> drawTomato()
                "brinjal" -> drawBrinjal()
                "okra" -> drawOkra()
                "cauliflower" -> drawCauliflower()
                "cabbage" -> drawCabbage()
                "spinach" -> drawSpinach()
                "fenugreek" -> drawFenugreek()
                "coriander" -> drawCoriander()
                "green_chilli" -> drawGreenChilli()
                "bottle_gourd" -> drawBottleGourd()
                "ridge_gourd" -> drawRidgeGourd()
                "bitter_gourd" -> drawBitterGourd()
                "cucumber" -> drawCucumber()
                "carrot" -> drawCarrot()
                "radish" -> drawRadish()
                "pumpkin" -> drawPumpkin()
                "capsicum" -> drawCapsicum()
                "peas" -> drawPeas()
                "beans" -> drawBeans()
                "ginger" -> drawGinger()
                "garlic" -> drawGarlic()
                "lemon" -> drawLemon()
                else -> drawGenericLeaf()
            }
        }
    }
}

private fun DrawScope.drawPotato() {
    val w = size.width
    val h = size.height
    drawOval(
        color = Color(0xFFD6A868),
        topLeft = Offset(w * 0.14f, h * 0.25f),
        size = Size(w * 0.62f, h * 0.48f)
    )
    drawOval(
        color = Color(0xFFE5BE83),
        topLeft = Offset(w * 0.34f, h * 0.36f),
        size = Size(w * 0.52f, h * 0.42f)
    )
    val eyeColor = Color(0xFF8C6239)
    drawCircle(eyeColor, w * 0.025f, Offset(w * 0.32f, h * 0.44f))
    drawCircle(eyeColor, w * 0.02f, Offset(w * 0.58f, h * 0.55f))
    drawCircle(eyeColor, w * 0.022f, Offset(w * 0.70f, h * 0.64f))
}

private fun DrawScope.drawOnion() {
    val w = size.width
    val h = size.height
    drawCircle(Color(0xFF9C2768), w * 0.29f, Offset(w * 0.5f, h * 0.58f))
    drawCircle(Color(0xFFC94A8E), w * 0.23f, Offset(w * 0.48f, h * 0.57f))
    val tip = Path().apply {
        moveTo(w * 0.43f, h * 0.34f)
        lineTo(w * 0.50f, h * 0.16f)
        lineTo(w * 0.57f, h * 0.34f)
        close()
    }
    drawPath(tip, Color(0xFF81C784))
    drawLine(Color(0xFFE8A4C8), Offset(w * 0.40f, h * 0.42f), Offset(w * 0.38f, h * 0.72f), strokeWidth = 3f)
}

private fun DrawScope.drawTomato() {
    val w = size.width
    val h = size.height
    drawCircle(Color(0xFFE53935), w * 0.31f, Offset(w * 0.5f, h * 0.56f))
    drawCircle(Color(0xFFFF7043), w * 0.10f, Offset(w * 0.39f, h * 0.44f))
    val stem = Path().apply {
        moveTo(w * 0.5f, h * 0.28f)
        lineTo(w * 0.36f, h * 0.22f)
        lineTo(w * 0.46f, h * 0.30f)
        lineTo(w * 0.5f, h * 0.14f)
        lineTo(w * 0.54f, h * 0.30f)
        lineTo(w * 0.64f, h * 0.22f)
        close()
    }
    drawPath(stem, Color(0xFF2E7D32))
}

private fun DrawScope.drawBrinjal() {
    val w = size.width
    val h = size.height
    drawOval(
        color = Color(0xFF5E1B7A),
        topLeft = Offset(w * 0.28f, h * 0.28f),
        size = Size(w * 0.44f, h * 0.60f)
    )
    drawOval(
        color = Color(0xFF8E3BAE),
        topLeft = Offset(w * 0.35f, h * 0.36f),
        size = Size(w * 0.12f, h * 0.30f)
    )
    val cap = Path().apply {
        moveTo(w * 0.32f, h * 0.34f)
        lineTo(w * 0.50f, h * 0.15f)
        lineTo(w * 0.68f, h * 0.34f)
        lineTo(w * 0.56f, h * 0.38f)
        lineTo(w * 0.50f, h * 0.30f)
        lineTo(w * 0.44f, h * 0.38f)
        close()
    }
    drawPath(cap, Color(0xFF2E7D32))
}

private fun DrawScope.drawOkra() {
    val w = size.width
    val h = size.height
    for (i in -1..1) {
        val xOff = i * w * 0.14f
        val path = Path().apply {
            moveTo(w * 0.5f + xOff, h * 0.16f)
            quadraticTo(w * 0.58f + xOff, h * 0.50f, w * 0.50f + xOff, h * 0.86f)
            quadraticTo(w * 0.42f + xOff, h * 0.50f, w * 0.50f + xOff, h * 0.16f)
            close()
        }
        drawPath(path, if (i == 0) Color(0xFF43A047) else Color(0xFF2E7D32))
    }
}

private fun DrawScope.drawCauliflower() {
    val w = size.width
    val h = size.height
    drawCircle(Color(0xFF43A047), w * 0.34f, Offset(w * 0.5f, h * 0.56f))
    val floret = Color(0xFFFFFDE7)
    drawCircle(floret, w * 0.18f, Offset(w * 0.50f, h * 0.40f))
    drawCircle(floret, w * 0.16f, Offset(w * 0.36f, h * 0.52f))
    drawCircle(floret, w * 0.16f, Offset(w * 0.64f, h * 0.52f))
    drawCircle(floret, w * 0.16f, Offset(w * 0.50f, h * 0.58f))
}

private fun DrawScope.drawCabbage() {
    val w = size.width
    val h = size.height
    drawCircle(Color(0xFF2E7D32), w * 0.33f, Offset(w * 0.5f, h * 0.52f))
    drawCircle(Color(0xFF66BB6A), w * 0.27f, Offset(w * 0.48f, h * 0.50f))
    drawCircle(Color(0xFFA5D6A7), w * 0.19f, Offset(w * 0.52f, h * 0.48f))
    drawArc(
        color = Color(0xFFE8F5E9),
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(w * 0.30f, h * 0.30f),
        size = Size(w * 0.40f, h * 0.40f),
        style = Stroke(width = 3f)
    )
}

private fun DrawScope.drawSpinach() {
    val w = size.width
    val h = size.height
    for ((dx, color) in listOf(-0.11f to Color(0xFF1B5E20), 0.11f to Color(0xFF2E7D32), 0f to Color(0xFF43A047))) {
        drawOval(
            color = color,
            topLeft = Offset(w * (0.33f + dx), h * 0.18f),
            size = Size(w * 0.34f, h * 0.52f)
        )
        drawLine(
            color = Color(0xFFA5D6A7),
            start = Offset(w * (0.50f + dx), h * 0.24f),
            end = Offset(w * (0.50f + dx), h * 0.84f),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawFenugreek() {
    val w = size.width
    val h = size.height
    drawLine(Color(0xFF2E7D32), Offset(w * 0.5f, h * 0.85f), Offset(w * 0.5f, h * 0.25f), strokeWidth = 5f)
    val centers = listOf(
        Offset(w * 0.35f, h * 0.42f),
        Offset(w * 0.65f, h * 0.42f),
        Offset(w * 0.50f, h * 0.26f),
        Offset(w * 0.36f, h * 0.62f),
        Offset(w * 0.64f, h * 0.62f)
    )
    centers.forEach { c ->
        drawCircle(Color(0xFF43A047), w * 0.10f, c)
    }
}

private fun DrawScope.drawCoriander() {
    val w = size.width
    val h = size.height
    drawLine(Color(0xFF388E3C), Offset(w * 0.5f, h * 0.86f), Offset(w * 0.5f, h * 0.30f), strokeWidth = 4f)
    drawLine(Color(0xFF388E3C), Offset(w * 0.5f, h * 0.60f), Offset(w * 0.30f, h * 0.38f), strokeWidth = 3f)
    drawLine(Color(0xFF388E3C), Offset(w * 0.5f, h * 0.60f), Offset(w * 0.70f, h * 0.38f), strokeWidth = 3f)
    listOf(
        Offset(w * 0.50f, h * 0.28f),
        Offset(w * 0.30f, h * 0.36f),
        Offset(w * 0.70f, h * 0.36f),
        Offset(w * 0.38f, h * 0.50f),
        Offset(w * 0.62f, h * 0.50f)
    ).forEach {
        drawCircle(Color(0xFF66BB6A), w * 0.11f, it)
    }
}

private fun DrawScope.drawGreenChilli() {
    val w = size.width
    val h = size.height
    val chilli1 = Path().apply {
        moveTo(w * 0.34f, h * 0.22f)
        quadraticTo(w * 0.72f, h * 0.42f, w * 0.46f, h * 0.84f)
        quadraticTo(w * 0.44f, h * 0.46f, w * 0.26f, h * 0.28f)
        close()
    }
    drawPath(chilli1, Color(0xFF2E7D32))
    drawLine(Color(0xFF81C784), Offset(w * 0.28f, h * 0.24f), Offset(w * 0.36f, h * 0.14f), strokeWidth = 4f, cap = StrokeCap.Round)
}

private fun DrawScope.drawBottleGourd() {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = Color(0xFF8BC34A),
        topLeft = Offset(w * 0.34f, h * 0.18f),
        size = Size(w * 0.32f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
    )
    drawCircle(Color(0xFF9CCC65), w * 0.21f, Offset(w * 0.5f, h * 0.64f))
    drawLine(Color(0xFF558B2F), Offset(w * 0.5f, h * 0.18f), Offset(w * 0.54f, h * 0.10f), strokeWidth = 5f, cap = StrokeCap.Round)
}

private fun DrawScope.drawRidgeGourd() {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = Color(0xFF33691E),
        topLeft = Offset(w * 0.36f, h * 0.14f),
        size = Size(w * 0.28f, h * 0.72f),
        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
    )
    for (x in listOf(0.43f, 0.50f, 0.57f)) {
        drawLine(Color(0xFF7CB342), Offset(w * x, h * 0.18f), Offset(w * x, h * 0.82f), strokeWidth = 2.5f)
    }
}

private fun DrawScope.drawBitterGourd() {
    val w = size.width
    val h = size.height
    drawOval(
        color = Color(0xFF2E7D32),
        topLeft = Offset(w * 0.33f, h * 0.16f),
        size = Size(w * 0.34f, h * 0.68f)
    )
    val bumpColor = Color(0xFF66BB6A)
    for (y in listOf(0.30f, 0.44f, 0.58f, 0.70f)) {
        drawCircle(bumpColor, w * 0.045f, Offset(w * 0.42f, h * y))
        drawCircle(bumpColor, w * 0.045f, Offset(w * 0.58f, h * (y + 0.04f)))
    }
}

private fun DrawScope.drawCucumber() {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = Color(0xFF2E7D32),
        topLeft = Offset(w * 0.20f, h * 0.36f),
        size = Size(w * 0.60f, h * 0.28f),
        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
    )
    drawRoundRect(
        color = Color(0xFF66BB6A),
        topLeft = Offset(w * 0.24f, h * 0.41f),
        size = Size(w * 0.52f, h * 0.08f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )
}

private fun DrawScope.drawCarrot() {
    val w = size.width
    val h = size.height
    val body = Path().apply {
        moveTo(w * 0.36f, h * 0.30f)
        lineTo(w * 0.64f, h * 0.30f)
        lineTo(w * 0.50f, h * 0.86f)
        close()
    }
    drawPath(body, Color(0xFFFF6D00))
    drawLine(Color(0xFF2E7D32), Offset(w * 0.50f, h * 0.30f), Offset(w * 0.40f, h * 0.14f), strokeWidth = 4f, cap = StrokeCap.Round)
    drawLine(Color(0xFF2E7D32), Offset(w * 0.50f, h * 0.30f), Offset(w * 0.50f, h * 0.12f), strokeWidth = 4f, cap = StrokeCap.Round)
    drawLine(Color(0xFF2E7D32), Offset(w * 0.50f, h * 0.30f), Offset(w * 0.60f, h * 0.14f), strokeWidth = 4f, cap = StrokeCap.Round)
}

private fun DrawScope.drawRadish() {
    val w = size.width
    val h = size.height
    val body = Path().apply {
        moveTo(w * 0.36f, h * 0.34f)
        quadraticTo(w * 0.50f, h * 0.24f, w * 0.64f, h * 0.34f)
        lineTo(w * 0.50f, h * 0.86f)
        close()
    }
    drawPath(body, Color(0xFFF5F5F5))
    drawPath(body, Color(0xFFD0D8D0), style = Stroke(width = 2.5f))
    drawCircle(Color(0xFF43A047), w * 0.10f, Offset(w * 0.44f, h * 0.22f))
    drawCircle(Color(0xFF2E7D32), w * 0.10f, Offset(w * 0.56f, h * 0.22f))
}

private fun DrawScope.drawPumpkin() {
    val w = size.width
    val h = size.height
    drawOval(Color(0xFFE65100), Offset(w * 0.18f, h * 0.32f), Size(w * 0.64f, h * 0.50f))
    drawOval(Color(0xFFFB8C00), Offset(w * 0.28f, h * 0.32f), Size(w * 0.44f, h * 0.50f))
    drawOval(Color(0xFFFFA726), Offset(w * 0.39f, h * 0.32f), Size(w * 0.22f, h * 0.50f))
    drawRoundRect(
        color = Color(0xFF33691E),
        topLeft = Offset(w * 0.46f, h * 0.18f),
        size = Size(w * 0.08f, h * 0.16f),
        cornerRadius = CornerRadius(4f, 4f)
    )
}

private fun DrawScope.drawCapsicum() {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = Color(0xFF2E7D32),
        topLeft = Offset(w * 0.24f, h * 0.28f),
        size = Size(w * 0.52f, h * 0.52f),
        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
    )
    drawOval(Color(0xFF43A047), Offset(w * 0.34f, h * 0.30f), Size(w * 0.32f, h * 0.48f))
    drawLine(Color(0xFF1B5E20), Offset(w * 0.50f, h * 0.28f), Offset(w * 0.50f, h * 0.16f), strokeWidth = 6f, cap = StrokeCap.Round)
}

private fun DrawScope.drawPeas() {
    val w = size.width
    val h = size.height
    drawArc(
        color = Color(0xFF2E7D32),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(w * 0.16f, h * 0.24f),
        size = Size(w * 0.68f, h * 0.48f),
        style = Stroke(width = w * 0.16f, cap = StrokeCap.Round)
    )
    listOf(0.32f, 0.44f, 0.56f, 0.68f).forEach { x ->
        drawCircle(Color(0xFF81C784), w * 0.065f, Offset(w * x, h * 0.64f))
    }
}

private fun DrawScope.drawBeans() {
    val w = size.width
    val h = size.height
    for (i in -1..1) {
        val offset = i * w * 0.12f
        drawLine(
            color = if (i == 0) Color(0xFF43A047) else Color(0xFF2E7D32),
            start = Offset(w * 0.32f + offset, h * 0.20f),
            end = Offset(w * 0.56f + offset, h * 0.80f),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawGinger() {
    val w = size.width
    val h = size.height
    val ginger = Color(0xFFD7A86E)
    val shadow = Color(0xFFC29054)
    drawOval(shadow, Offset(w * 0.22f, h * 0.42f), Size(w * 0.56f, h * 0.30f))
    drawOval(ginger, Offset(w * 0.26f, h * 0.26f), Size(w * 0.22f, h * 0.28f))
    drawOval(ginger, Offset(w * 0.50f, h * 0.28f), Size(w * 0.24f, h * 0.26f))
    drawOval(ginger, Offset(w * 0.20f, h * 0.46f), Size(w * 0.56f, h * 0.26f))
}

private fun DrawScope.drawGarlic() {
    val w = size.width
    val h = size.height
    drawCircle(Color(0xFFF3EFEA), w * 0.28f, Offset(w * 0.5f, h * 0.58f))
    drawCircle(Color(0xFFFFFFFF), w * 0.18f, Offset(w * 0.42f, h * 0.58f))
    drawCircle(Color(0xFFFFFFFF), w * 0.18f, Offset(w * 0.58f, h * 0.58f))
    drawLine(Color(0xFFD7CCC8), Offset(w * 0.50f, h * 0.30f), Offset(w * 0.50f, h * 0.16f), strokeWidth = 5f, cap = StrokeCap.Round)
}

private fun DrawScope.drawLemon() {
    val w = size.width
    val h = size.height
    drawOval(
        color = Color(0xFFFDD835),
        topLeft = Offset(w * 0.20f, h * 0.30f),
        size = Size(w * 0.60f, h * 0.48f)
    )
    drawOval(
        color = Color(0xFFFFEE58),
        topLeft = Offset(w * 0.28f, h * 0.34f),
        size = Size(w * 0.24f, h * 0.18f)
    )
    drawOval(
        color = Color(0xFF43A047),
        topLeft = Offset(w * 0.54f, h * 0.18f),
        size = Size(w * 0.20f, h * 0.14f)
    )
}

private fun DrawScope.drawGenericLeaf() {
    val w = size.width
    val h = size.height
    drawOval(
        color = Color(0xFF43A047),
        topLeft = Offset(w * 0.25f, h * 0.20f),
        size = Size(w * 0.50f, h * 0.60f)
    )
}
