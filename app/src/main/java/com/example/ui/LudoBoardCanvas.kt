package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.engine.BoardPoint
import com.example.engine.LudoBoardGeometry
import com.example.model.LudoGameState
import com.example.model.PlayerColor
import com.example.model.TokenState
import com.example.model.TurnPhase
import com.example.ui.theme.BoardDarkInk
import com.example.ui.theme.BoardGridLine
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryBoard
import com.example.ui.theme.IvoryTileAlt
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.SafeStarTint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class RenderedToken(
  val token: TokenState,
  val boardPoint: BoardPoint,
  val radiusFraction: Float,
  val isLegal: Boolean,
  val isCurrentTurnOwner: Boolean,
)

@Composable
fun LudoBoardCanvas(
  gameState: LudoGameState,
  onTokenTapped: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "ludo_pulse")
  val pulse by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 850, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pulse_factor",
    )

  val activeColor = gameState.currentPlayer.color
  val canSelectHuman =
    gameState.phase == TurnPhase.SELECTING_TOKEN && !gameState.currentPlayer.isBot

  val renderedTokens = computeRenderedTokens(gameState)

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = RoyalNavyCard,
    border = BorderStroke(2.5.dp, ImperialGold.copy(alpha = 0.78f)),
    shadowElevation = 12.dp,
    modifier = modifier.aspectRatio(1f),
  ) {
    Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
      Canvas(
        modifier =
          Modifier
            .fillMaxSize()
            .testTag("ludo_board_canvas")
            .semantics { contentDescription = "Ludo game board" }
            .pointerInput(renderedTokens, canSelectHuman) {
              detectTapGestures { tapOffset ->
                if (!canSelectHuman) return@detectTapGestures
                val cellSize = size.width / 15f
                if (cellSize <= 0f) return@detectTapGestures
                val tapX = tapOffset.x / cellSize
                val tapY = tapOffset.y / cellSize

                val hit =
                  renderedTokens
                    .filter { it.isLegal }
                    .map { it to hypot(it.boardPoint.x - tapX, it.boardPoint.y - tapY) }
                    .filter { (_, dist) -> dist <= 1.25f }
                    .minByOrNull { (_, dist) -> dist }
                    ?.first

                if (hit != null) {
                  onTokenTapped(hit.token.id)
                }
              }
            }
      ) {
        val boardSize = size.minDimension
        val cell = boardSize / 15f

        // Base ivory board
        drawRoundRect(
          color = IvoryBoard,
          topLeft = Offset.Zero,
          size = Size(boardSize, boardSize),
          cornerRadius = CornerRadius(cell * 0.45f, cell * 0.45f),
        )

        // Draw 52 outer track tiles
        LudoBoardGeometry.OUTER_TRACK_CELLS.forEachIndexed { trackIdx, (col, row) ->
          val startOwner = PlayerColor.entries.firstOrNull { it.startTrackIndex == trackIdx }
          val isStar = trackIdx in LudoBoardGeometry.STAR_OUTER_INDICES
          val tileColor =
            when {
              startOwner != null -> startOwner.primary
              isStar -> IvoryTileAlt
              else -> IvoryBoard
            }
          val topLeft = Offset(col * cell, row * cell)
          drawRect(color = tileColor, topLeft = topLeft, size = Size(cell, cell))
          drawRect(
            color = BoardGridLine,
            topLeft = topLeft,
            size = Size(cell, cell),
            style = Stroke(width = 1.2f),
          )
          if (startOwner != null) {
            drawStar(
              center = Offset((col + 0.5f) * cell, (row + 0.5f) * cell),
              outerRadius = cell * 0.30f,
              innerRadius = cell * 0.13f,
              color = Color.White.copy(alpha = 0.92f),
            )
          } else if (isStar) {
            drawStar(
              center = Offset((col + 0.5f) * cell, (row + 0.5f) * cell),
              outerRadius = cell * 0.31f,
              innerRadius = cell * 0.14f,
              color = SafeStarTint.copy(alpha = 0.8f),
            )
          }
        }

        // Draw 4 Home Stretch Lanes
        PlayerColor.entries.forEach { color ->
          LudoBoardGeometry.homeStretchCells(color).forEach { (col, row) ->
            val topLeft = Offset(col * cell, row * cell)
            drawRect(color = color.primary, topLeft = topLeft, size = Size(cell, cell))
            drawRect(
              color = Color.White.copy(alpha = 0.55f),
              topLeft = topLeft,
              size = Size(cell, cell),
              style = Stroke(width = 1.2f),
            )
          }
        }

        // Draw 4 Corner Yards (6x6 each)
        drawCornerYard(PlayerColor.RED, 0f, 0f, cell, activeColor == PlayerColor.RED, pulse)
        drawCornerYard(PlayerColor.GREEN, 9f, 0f, cell, activeColor == PlayerColor.GREEN, pulse)
        drawCornerYard(PlayerColor.YELLOW, 9f, 9f, cell, activeColor == PlayerColor.YELLOW, pulse)
        drawCornerYard(PlayerColor.BLUE, 0f, 9f, cell, activeColor == PlayerColor.BLUE, pulse)

        // Draw Center 3x3 Home Crown Triangles
        drawCenterHomeTriangles(cell)

        // Sort back-to-front by Y so lower 3D pawns naturally overlap higher ones,
        // with legal movable tokens elevated on top
        val sortedTokens =
          renderedTokens.sortedWith(
            compareBy<RenderedToken> { it.boardPoint.y }
              .thenBy { it.isCurrentTurnOwner }
              .thenBy { it.isLegal }
          )
        sortedTokens.forEach { item ->
          draw3DPawn(
            center = Offset(item.boardPoint.x * cell, item.boardPoint.y * cell),
            radius = item.radiusFraction * cell,
            color = item.token.owner,
            isLegal = item.isLegal,
            pulse = pulse,
          )
        }
      }
    }
  }
}

private fun computeRenderedTokens(gameState: LudoGameState): List<RenderedToken> {
  val currentColor = gameState.currentPlayer.color
  val allTokens = gameState.players.flatMap { it.tokens }

  val grouped =
    allTokens.groupBy { token ->
      if (token.isInYard || token.isHome) {
        "slot_${token.owner.name}_${token.id}"
      } else {
        val pt = LudoBoardGeometry.pointForToken(token)
        "cell_${pt.x}_${pt.y}"
      }
    }

  val result = mutableListOf<RenderedToken>()
  grouped.values.forEach { stack ->
    if (stack.size == 1) {
      val t = stack.first()
      val isLegal =
        gameState.phase == TurnPhase.SELECTING_TOKEN &&
          t.owner == currentColor &&
          t.id in gameState.legalTokenIds
      result +=
        RenderedToken(
          token = t,
          boardPoint = LudoBoardGeometry.pointForToken(t),
          radiusFraction = if (t.isHome) 0.24f else 0.40f,
          isLegal = isLegal,
          isCurrentTurnOwner = t.owner == currentColor,
        )
    } else {
      val base = LudoBoardGeometry.pointForToken(stack.first())
      val count = stack.size
      val offsetDist = if (count == 2) 0.17f else 0.20f
      val smallRadius = if (count <= 2) 0.30f else 0.25f
      stack.forEachIndexed { idx, t ->
        val angle = (2.0 * PI * idx / count) - PI / 4.0
        val pt =
          BoardPoint(
            x = base.x + (cos(angle) * offsetDist).toFloat(),
            y = base.y + (sin(angle) * offsetDist).toFloat(),
          )
        val isLegal =
          gameState.phase == TurnPhase.SELECTING_TOKEN &&
            t.owner == currentColor &&
            t.id in gameState.legalTokenIds
        result +=
          RenderedToken(
            token = t,
            boardPoint = pt,
            radiusFraction = smallRadius,
            isLegal = isLegal,
            isCurrentTurnOwner = t.owner == currentColor,
          )
      }
    }
  }
  return result
}

private fun DrawScope.drawCornerYard(
  color: PlayerColor,
  startCol: Float,
  startRow: Float,
  cell: Float,
  isActive: Boolean,
  pulse: Float,
) {
  val origin = Offset(startCol * cell, startRow * cell)
  val yardSize = 6f * cell

  drawRect(color = color.primary, topLeft = origin, size = Size(yardSize, yardSize))
  drawRect(
    color = BoardDarkInk.copy(alpha = 0.22f),
    topLeft = origin,
    size = Size(yardSize, yardSize),
    style = Stroke(width = 1.6f),
  )

  if (isActive) {
    drawRect(
      color = ImperialGold.copy(alpha = 0.45f + 0.45f * pulse),
      topLeft = origin + Offset(3f, 3f),
      size = Size(yardSize - 6f, yardSize - 6f),
      style = Stroke(width = 5f + 2f * pulse),
    )
  }

  val inset = 0.85f * cell
  val innerSize = yardSize - inset * 2f
  drawRoundRect(
    color = IvoryBoard,
    topLeft = origin + Offset(inset, inset),
    size = Size(innerSize, innerSize),
    cornerRadius = CornerRadius(cell * 0.65f, cell * 0.65f),
  )
  drawRoundRect(
    color = color.dark.copy(alpha = 0.35f),
    topLeft = origin + Offset(inset, inset),
    size = Size(innerSize, innerSize),
    cornerRadius = CornerRadius(cell * 0.65f, cell * 0.65f),
    style = Stroke(width = 2f),
  )

  for (id in 0..3) {
    val pt = LudoBoardGeometry.yardPoint(color, id)
    val c = Offset(pt.x * cell, pt.y * cell)
    drawCircle(
      color = color.light,
      radius = cell * 0.52f,
      center = c,
    )
    drawCircle(
      color = color.primary.copy(alpha = 0.55f),
      radius = cell * 0.52f,
      center = c,
      style = Stroke(width = 2.2f),
    )
  }
}

private fun DrawScope.drawCenterHomeTriangles(cell: Float) {
  val left = 6f * cell
  val top = 6f * cell
  val right = 9f * cell
  val bottom = 9f * cell
  val center = Offset(7.5f * cell, 7.5f * cell)

  drawPath(
    path =
      Path().apply {
        moveTo(left, top)
        lineTo(center.x, center.y)
        lineTo(left, bottom)
        close()
      },
    color = PlayerColor.RED.primary,
  )
  drawPath(
    path =
      Path().apply {
        moveTo(left, top)
        lineTo(right, top)
        lineTo(center.x, center.y)
        close()
      },
    color = PlayerColor.GREEN.primary,
  )
  drawPath(
    path =
      Path().apply {
        moveTo(right, top)
        lineTo(right, bottom)
        lineTo(center.x, center.y)
        close()
      },
    color = PlayerColor.YELLOW.primary,
  )
  drawPath(
    path =
      Path().apply {
        moveTo(left, bottom)
        lineTo(center.x, center.y)
        lineTo(right, bottom)
        close()
      },
    color = PlayerColor.BLUE.primary,
  )

  drawLine(Color.White, Offset(left, top), Offset(right, bottom), strokeWidth = 2.2f)
  drawLine(Color.White, Offset(right, top), Offset(left, bottom), strokeWidth = 2.2f)
  drawRect(
    color = BoardDarkInk.copy(alpha = 0.3f),
    topLeft = Offset(left, top),
    size = Size(3f * cell, 3f * cell),
    style = Stroke(width = 2f),
  )

  drawCircle(color = ImperialGold, radius = cell * 0.44f, center = center)
  drawCircle(
    color = Color.White,
    radius = cell * 0.44f,
    center = center,
    style = Stroke(width = 2f),
  )
  drawStar(
    center = center,
    outerRadius = cell * 0.27f,
    innerRadius = cell * 0.12f,
    color = BoardDarkInk,
  )
}

/**
 * Renders a sculptural 3D Ludo pawn ("goti") with cast ground shadow,
 * beveled pedestal skirt, shaded conical torso, and glossy spherical crown.
 */
private fun DrawScope.draw3DPawn(
  center: Offset,
  radius: Float,
  color: PlayerColor,
  isLegal: Boolean,
  pulse: Float,
) {
  val lift = if (isLegal) radius * (0.16f + 0.16f * pulse) else 0f
  val baseCenter = Offset(center.x, center.y + radius * 0.22f)

  // Pulsing golden halo under movable tokens
  if (isLegal) {
    drawOval(
      color = ImperialGold.copy(alpha = 0.50f + 0.45f * pulse),
      topLeft =
        Offset(
          baseCenter.x - radius * (1.28f + 0.18f * pulse),
          baseCenter.y - radius * (0.78f + 0.12f * pulse),
        ),
      size =
        Size(
          radius * 2f * (1.28f + 0.18f * pulse),
          radius * 2f * (0.78f + 0.12f * pulse),
        ),
    )
    drawOval(
      color = Color.White.copy(alpha = 0.9f),
      topLeft = Offset(baseCenter.x - radius * 1.15f, baseCenter.y - radius * 0.70f),
      size = Size(radius * 2.30f, radius * 1.40f),
      style = Stroke(width = 2.2f),
    )
  }

  // Soft cast shadow on board surface
  drawOval(
    color = Color.Black.copy(alpha = if (isLegal) 0.42f else 0.34f),
    topLeft = Offset(baseCenter.x - radius * 0.98f, baseCenter.y - radius * 0.46f),
    size = Size(radius * 1.96f, radius * 1.12f),
  )

  val liftedBase = Offset(baseCenter.x, baseCenter.y - lift)

  // 3D pedestal base outer white rim (gives clean pop over matching color tiles)
  drawOval(
    color = Color.White.copy(alpha = 0.95f),
    topLeft = Offset(liftedBase.x - radius * 0.95f, liftedBase.y - radius * 0.58f),
    size = Size(radius * 1.90f, radius * 1.16f),
  )

  // 3D pedestal dark bottom skirt
  drawOval(
    color = color.dark,
    topLeft = Offset(liftedBase.x - radius * 0.87f, liftedBase.y - radius * 0.48f),
    size = Size(radius * 1.74f, radius * 1.02f),
  )

  // Pedestal top bevel face
  val bevelY = liftedBase.y - radius * 0.13f
  drawOval(
    brush =
      Brush.linearGradient(
        colors = listOf(color.light, color.primary, color.dark),
        start = Offset(liftedBase.x - radius * 0.85f, bevelY - radius * 0.45f),
        end = Offset(liftedBase.x + radius * 0.85f, bevelY + radius * 0.45f),
      ),
    topLeft = Offset(liftedBase.x - radius * 0.85f, bevelY - radius * 0.46f),
    size = Size(radius * 1.70f, radius * 0.92f),
  )

  // Subtle white collar ring on base top
  drawOval(
    color = Color.White.copy(alpha = 0.45f),
    topLeft = Offset(liftedBase.x - radius * 0.72f, bevelY - radius * 0.36f),
    size = Size(radius * 1.44f, radius * 0.72f),
    style = Stroke(width = 1.2f),
  )

  // Tapered 3D conical body rising from base to neck
  val neckY = liftedBase.y - radius * 0.78f
  val conePath =
    Path().apply {
      moveTo(liftedBase.x - radius * 0.62f, bevelY + radius * 0.04f)
      lineTo(liftedBase.x - radius * 0.25f, neckY)
      lineTo(liftedBase.x + radius * 0.25f, neckY)
      lineTo(liftedBase.x + radius * 0.62f, bevelY + radius * 0.04f)
      quadraticTo(liftedBase.x, bevelY + radius * 0.26f, liftedBase.x - radius * 0.62f, bevelY + radius * 0.04f)
      close()
    }
  drawPath(
    path = conePath,
    brush =
      Brush.horizontalGradient(
        colors = listOf(color.light, color.primary, color.dark),
        startX = liftedBase.x - radius * 0.62f,
        endX = liftedBase.x + radius * 0.62f,
      ),
  )
  drawPath(
    path = conePath,
    color = Color.White.copy(alpha = 0.55f),
    style = Stroke(width = 1.2f),
  )

  // 3D spherical crown knob on top
  val headRadius = radius * 0.53f
  val headCenter = Offset(liftedBase.x, neckY - headRadius * 0.38f)

  // Thin white edge for crisp 3D separation
  drawCircle(
    color = Color.White.copy(alpha = 0.94f),
    radius = headRadius + 1.4f,
    center = headCenter,
  )

  // Shaded 3D sphere gradient
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(Color.White, color.light, color.primary, color.dark),
        center = headCenter - Offset(headRadius * 0.34f, headRadius * 0.36f),
        radius = headRadius * 1.45f,
      ),
    radius = headRadius,
    center = headCenter,
  )

  // Glossy specular catchlight
  drawCircle(
    color = Color.White.copy(alpha = 0.72f),
    radius = headRadius * 0.24f,
    center = headCenter - Offset(headRadius * 0.30f, headRadius * 0.32f),
  )
}

private fun DrawScope.drawStar(
  center: Offset,
  outerRadius: Float,
  innerRadius: Float,
  color: Color,
) {
  val path = Path()
  val points = 5
  var angle = -PI / 2.0
  val step = PI / points
  for (i in 0 until points * 2) {
    val r = if (i % 2 == 0) outerRadius else innerRadius
    val x = center.x + (cos(angle) * r).toFloat()
    val y = center.y + (sin(angle) * r).toFloat()
    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    angle += step
  }
  path.close()
  drawPath(path = path, color = color)
}
