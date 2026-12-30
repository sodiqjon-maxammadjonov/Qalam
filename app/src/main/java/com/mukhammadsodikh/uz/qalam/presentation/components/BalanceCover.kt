package com.mukhammadsodikh.uz.qalam.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mukhammadsodikh.uz.qalam.core.design.Art
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.core.design.Manrope
import com.mukhammadsodikh.uz.qalam.core.design.ink

@Composable
internal fun BalanceCover(
    label: String,
    value: String,
    action: String,
    cover: Int,
    modifier: Modifier = Modifier,
    contrast: Boolean = false,
    hidden: Boolean = false,
    toggleDescription: String = "",
    onToggle: (() -> Unit)? = null,
) {
    val night = cover == 3
    val color = if (night) Color.White else ink
    Box(modifier.fillMaxWidth().heightIn(min = 181.dp).clip(RoundedCornerShape(27.dp))) {
        Art(cover, Modifier.matchParentSize())
        if (contrast) {
            val tint = if (night) ink.copy(alpha = .54f) else Color.White.copy(alpha = .65f)
            Box(Modifier.matchParentSize().background(tint))
        }
        Column(
            Modifier.fillMaxWidth(.65f).padding(start = 19.dp, top = 14.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    Modifier.weight(1f, fill = false),
                    color = color,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = Manrope,
                )
                if (onToggle != null) {
                    IconButton(onClick = onToggle) {
                        Glyph(if (hidden) "eyeoff" else "eye", color, 21, toggleDescription)
                    }
                }
            }
            BasicText(
                text = value,
                style =
                    TextStyle(color = color, fontFamily = Manrope, fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize =
                    TextAutoSize.StepBased(12.sp, if (onToggle == null) 25.sp else 34.sp, 1.sp),
            )
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier.clip(CircleShape)
                    .background(Color.White.copy(alpha = .79f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    action,
                    Modifier.weight(1f, fill = false),
                    color = ink,
                    fontFamily = Manrope,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Glyph("chevronright", ink, 14)
            }
        }
    }
}

@Preview(name = "Телефон", widthDp = 380)
@Preview(name = "Компактный экран", widthDp = 288, fontScale = 1.3f)
@Composable
private fun BalanceCoverPreview() {
    BalanceCover("Общий баланс", "4 860 €", "Счета · 3", 0, onToggle = {})
}

@Preview(name = "Ночная обложка", widthDp = 380)
@Composable
private fun NightCoverPreview() {
    BalanceCover("Общий баланс", "••••", "Счета · 2", 3, hidden = true, onToggle = {})
}
