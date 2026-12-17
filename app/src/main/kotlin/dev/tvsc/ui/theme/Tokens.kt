package dev.tvsc.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tvsc.R

/**
 * Tokens da Etapa 2 (docs/02-ux-ui.md). Geometria do design em px (1920×1080) convertida para dp (÷2).
 * Tipografia (decisão registrada em docs/02-ux-ui.md): títulos em Google Sans Flex Bold
 * (OFL 1.1, empacotada em res/font — licenças em assets/); descrições/labels em Roboto
 * (fonte do sistema Android TV).
 */
object Tv {
    // cores (tokens)
    val surface = Color(0xFF10182B)
    val raised = Color(0xFF1B2233)
    val focus = Color(0xFF263248)
    val border = Color(0xFF64748E)
    val textPrimary = Color(0xFFF7F1E3)
    val textSecondary = Color(0xFF9AA7BD)
    val textDisabled = Color(0xFF7D8896)
    val accent = Color(0xFFFFC24B)
    val accentContrast = Color(0xFF10182B)
    val statusOff = Color(0xFF707B8C)
    val danger = Color(0xFFF87171)
    val track = Color(0xFF232E45)
    val plusBlue = Color(0xFF4DA3FF)
    val minusRed = Color(0xFFF87171)
    val pressedDark = Color(0xFFE0A836)

    // geometria (dp)
    val pad = 16.dp          // 32px
    val gapInner = 8.dp      // 16px
    val gapZone = 24.dp      // 48px
    val radiusCard = 8.dp    // 16px
    val radiusControl = 8.dp // 16px (medido no protótipo Figma)
    val radiusPill = 12.dp   // 24px
    val btnH = 36.dp         // 72px
    val stepSize = 32.dp     // 64px
    val thumb = 20.dp        // 40px
    val trackH = 8.dp        // 16px
    val titleSp = 28.sp      // 56px
    val headingSp = 18.sp    // 36px
    val bodySp = 14.sp       // 28px
    val smallSp = 12.sp      // 24px
    val timeSp = 24.sp       // 48px

    // fontes: títulos (Google Sans Flex Bold) e descrições (Roboto do sistema)
    val titleFont = FontFamily(Font(R.font.google_sans_flex_bold))
}