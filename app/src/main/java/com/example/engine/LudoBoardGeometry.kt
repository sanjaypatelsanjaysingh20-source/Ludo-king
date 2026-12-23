package com.example.engine

import com.example.model.PlayerColor
import com.example.model.TokenState

/**
 * Coordinates in 15x15 Ludo board space (0f..15f).
 * Each square tile has center at (col + 0.5f, row + 0.5f).
 */
data class BoardPoint(val x: Float, val y: Float)

object LudoBoardGeometry {

  val SAFE_OUTER_INDICES: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)
  val START_OUTER_INDICES: Set<Int> = setOf(0, 13, 26, 39)
  val STAR_OUTER_INDICES: Set<Int> = setOf(8, 21, 34, 47)

  // 52 outer track tiles (col, row) clockwise starting at Red's start (1, 6)
  val OUTER_TRACK_CELLS: List<Pair<Int, Int>> = listOf(
    // 0..4: Red arm top row moving right
    1 to 6, 2 to 6, 3 to 6, 4 to 6, 5 to 6,
    // 5..10: Top arm left col moving up
    6 to 5, 6 to 4, 6 to 3, 6 to 2, 6 to 1, 6 to 0,
    // 11..12: Top edge
    7 to 0, 8 to 0,
    // 13..17: Top arm right col moving down (13 = Green start)
    8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5,
    // 18..23: Right arm top row moving right
    9 to 6, 10 to 6, 11 to 6, 12 to 6, 13 to 6, 14 to 6,
    // 24..25: Right edge
    14 to 7, 14 to 8,
    // 26..30: Right arm bottom row moving left (26 = Yellow start)
    13 to 8, 12 to 8, 11 to 8, 10 to 8, 9 to 8,
    // 31..36: Bottom arm right col moving down
    8 to 9, 8 to 10, 8 to 11, 8 to 12, 8 to 13, 8 to 14,
    // 37..38: Bottom edge
    7 to 14, 6 to 14,
    // 39..43: Bottom arm left col moving up (39 = Blue start)
    6 to 13, 6 to 12, 6 to 11, 6 to 10, 6 to 9,
    // 44..49: Left arm bottom row moving left
    5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8,
    // 50..51: Left edge
    0 to 7, 0 to 6,
  )

  private val HOME_STRETCH_CELLS: Map<PlayerColor, List<Pair<Int, Int>>> = mapOf(
    PlayerColor.RED to listOf(1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7),
    PlayerColor.GREEN to listOf(7 to 1, 7 to 2, 7 to 3, 7 to 4, 7 to 5),
    PlayerColor.YELLOW to listOf(13 to 7, 12 to 7, 11 to 7, 10 to 7, 9 to 7),
    PlayerColor.BLUE to listOf(7 to 13, 7 to 12, 7 to 11, 7 to 10, 7 to 9),
  )

  // Yard token base centers inside each 6x6 corner yard
  fun yardPoint(color: PlayerColor, tokenId: Int): BoardPoint {
    val baseOrigin = when (color) {
      PlayerColor.RED -> 0f to 0f
      PlayerColor.GREEN -> 9f to 0f
      PlayerColor.YELLOW -> 9f to 9f
      PlayerColor.BLUE -> 0f to 9f
    }
    val localSlot = when (tokenId) {
      0 -> 2.15f to 2.15f
      1 -> 3.85f to 2.15f
      2 -> 2.15f to 3.85f
      else -> 3.85f to 3.85f
    }
    return BoardPoint(baseOrigin.first + localSlot.first, baseOrigin.second + localSlot.second)
  }

  // Finished token anchor points arranged neatly inside each home triangle
  fun homeTrianglePoint(color: PlayerColor, tokenId: Int): BoardPoint {
    val slot = tokenId % 4
    val spread = (slot - 1.5f) * 0.28f
    return when (color) {
      PlayerColor.RED -> BoardPoint(6.42f, 7.5f + spread)
      PlayerColor.GREEN -> BoardPoint(7.5f + spread, 6.42f)
      PlayerColor.YELLOW -> BoardPoint(8.58f, 7.5f + spread)
      PlayerColor.BLUE -> BoardPoint(7.5f + spread, 8.58f)
    }
  }

  fun pointForProgress(color: PlayerColor, tokenId: Int, progress: Int): BoardPoint {
    return when {
      progress < 0 -> yardPoint(color, tokenId)
      progress in 0..50 -> {
        val trackIndex = (color.startTrackIndex + progress) % 52
        val (col, row) = OUTER_TRACK_CELLS[trackIndex]
        BoardPoint(col + 0.5f, row + 0.5f)
      }
      progress in 51..55 -> {
        val stretch = HOME_STRETCH_CELLS.getValue(color)
        val (col, row) = stretch[progress - 51]
        BoardPoint(col + 0.5f, row + 0.5f)
      }
      else -> homeTrianglePoint(color, tokenId)
    }
  }

  fun pointForToken(token: TokenState): BoardPoint =
    pointForProgress(token.owner, token.id, token.progress)

  fun isSafeTrackIndex(trackIndex: Int): Boolean = trackIndex in SAFE_OUTER_INDICES

  fun homeStretchCells(color: PlayerColor): List<Pair<Int, Int>> =
    HOME_STRETCH_CELLS.getValue(color)
}
