package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.PlayerColor
import com.example.ui.theme.BoardDarkInk
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryBoard

@Composable
fun DiceView(
  value: Int,
  isRolling: Boolean,
  canRoll: Boolean,
  isActiveOwner: Boolean,
  ownerColor: PlayerColor,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  size: Dp = 54.dp,
) {
  val rotation by
    animateFloatAsState(
      targetValue = if (isRolling) 360f else 0f,
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMediumLow,
        ),
      label = "dice_rotation",
    )

  val scale by
    animateFloatAsState(
      targetValue =
        when {
          isRolling -> 1.14f
          canRoll -> 1.06f
          isActiveOwner -> 1.0f
          else -> 0.88f
        },
      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
      label = "dice_scale",
    )

  Surface(
    onClick = onClick,
    enabled = canRoll,
    shape = RoundedCornerShape(14.dp),
    color = if (isActiveOwner) IvoryBoard else IvoryBoard.copy(alpha = 0.22f),
    border =
      BorderStroke(
        width = if (canRoll) 2.5.dp else 1.4.dp,
        color =
          when {
            canRoll -> ImperialGold
            isActiveOwner -> ownerColor.primary
            else -> ownerColor.primary.copy(alpha = 0.38f)
          },
      ),
    shadowElevation = if (canRoll) 10.dp else if (isActiveOwner) 4.dp else 0.dp,
    modifier =
      modifier
        .size(size)
        .graphicsLayer {
          rotationZ = rotation
          scaleX = scale
          scaleY = scale
        }
        .semantics {
          contentDescription =
            if (isActiveOwner) "Dice showing $value" + if (canRoll) ", tap to roll" else ""
            else "${ownerColor.displayName} dice dock"
        },
  ) {
    Box(
      modifier = Modifier.fillMaxSize().padding(6.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        // Subtle 3D inner face bevel
        if (isActiveOwner) {
          drawRoundRect(
            brush =
              Brush.linearGradient(
                colors = listOf(Color.White, Color(0xFFE7DFCF)),
                start = Offset.Zero,
                end = Offset(this.size.width, this.size.height),
              ),
            topLeft = Offset.Zero,
            size = Size(this.size.width, this.size.height),
            cornerRadius = CornerRadius(this.size.minDimension * 0.18f),
          )
        }

        val pipRadius = this.size.minDimension * 0.115f
        val left = this.size.width * 0.23f
        val midX = this.size.width * 0.50f
        val right = this.size.width * 0.77f
        val top = this.size.height * 0.23f
        val midY = this.size.height * 0.50f
        val bottom = this.size.height * 0.77f

        val pips =
          when (value) {
            1 -> listOf(Offset(midX, midY))
            2 -> listOf(Offset(left, top), Offset(right, bottom))
            3 -> listOf(Offset(left, top), Offset(midX, midY), Offset(right, bottom))
            4 ->
              listOf(
                Offset(left, top),
                Offset(right, top),
                Offset(left, bottom),
                Offset(right, bottom),
              )
            5 ->
              listOf(
                Offset(left, top),
                Offset(right, top),
                Offset(midX, midY),
                Offset(left, bottom),
                Offset(right, bottom),
              )
            else ->
              listOf(
                Offset(left, top),
                Offset(right, top),
                Offset(left, midY),
                Offset(right, midY),
                Offset(left, bottom),
                Offset(right, bottom),
              )
          }

        val pipColor =
          when {
            !isActiveOwner -> Color.White.copy(alpha = 0.28f)
            value == 6 -> ownerColor.primary
            else -> BoardDarkInk
          }
        pips.forEach { pos ->
          if (isActiveOwner) {
            drawCircle(
              color = Color.Black.copy(alpha = 0.14f),
              radius = pipRadius,
              center = pos + Offset(0f, 1.5f),
            )
          }
          drawCircle(
            color = pipColor,
            radius = pipRadius,
            center = pos,
          )
        }
      }
    }
  }
}
