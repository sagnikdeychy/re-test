package com.lichess.mobile.ui.game

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import com.lichess.mobile.R

class ChessBoardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    interface OnMoveListener {
        fun onMove(from: String, to: String)
    }

    var onMoveListener: OnMoveListener? = null
    var isFlipped: Boolean = false
    var isInteractive: Boolean = true

    private val lightSquareColor = Color.parseColor("#F0D9B5")
    private val darkSquareColor = Color.parseColor("#B58863")
    private val selectedColor = Color.parseColor("#7FFF0000")
    private val lastMoveColor = Color.parseColor("#7FFFFF00")
    private val legalMoveColor = Color.parseColor("#7F00FF00")
    private val checkColor = Color.parseColor("#AFFB0000")

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
    }

    private var squareSize = 0f
    private var selectedSquare: String? = null
    private var lastMove: Pair<String, String>? = null
    private var legalMoves: List<String> = emptyList()
    private var kingInCheck: String? = null

    // Piece representation using Unicode chess symbols
    private val pieceSymbols = mapOf(
        'K' to "♔", 'Q' to "♕", 'R' to "♖", 'B' to "♗", 'N' to "♘", 'P' to "♙",
        'k' to "♚", 'q' to "♛", 'r' to "♜", 'b' to "♝", 'n' to "♞", 'p' to "♟"
    )

    private var boardState: Array<CharArray> = Array(8) { CharArray(8) { '.' } }

    fun setPosition(fen: String) {
        boardState = parseFen(fen)
        invalidate()
    }

    fun setLastMove(from: String, to: String) {
        lastMove = Pair(from, to)
        invalidate()
    }

    fun setLegalMoves(moves: List<String>) {
        legalMoves = moves
        invalidate()
    }

    fun setKingInCheck(square: String?) {
        kingInCheck = square
        invalidate()
    }

    fun clearSelection() {
        selectedSquare = null
        legalMoves = emptyList()
        invalidate()
    }

    private fun parseFen(fen: String): Array<CharArray> {
        val board = Array(8) { CharArray(8) { '.' } }
        val position = fen.split(" ")[0]
        val ranks = position.split("/")

        for (rank in 0 until 8) {
            var file = 0
            val rankStr = if (rank < ranks.size) ranks[rank] else continue
            for (ch in rankStr) {
                if (ch.isDigit()) {
                    file += ch.digitToInt()
                } else {
                    if (file < 8) {
                        board[rank][file] = ch
                        file++
                    }
                }
            }
        }
        return board
    }

    private fun squareToCoords(square: String): Pair<Int, Int> {
        val file = square[0] - 'a'
        val rank = 8 - (square[1] - '0')
        return if (isFlipped) Pair(7 - file, 7 - rank) else Pair(file, rank)
    }

    private fun coordsToSquare(col: Int, row: Int): String {
        val file = if (isFlipped) 7 - col else col
        val rank = if (isFlipped) row + 1 else 8 - row
        return "${'a' + file}$rank"
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = minOf(
            MeasureSpec.getSize(widthMeasureSpec),
            MeasureSpec.getSize(heightMeasureSpec)
        )
        setMeasuredDimension(size, size)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        squareSize = minOf(w, h) / 8f
        textPaint.textSize = squareSize * 0.7f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawBoard(canvas)
        drawPieces(canvas)
        drawCoordinates(canvas)
    }

    private fun drawBoard(canvas: Canvas) {
        for (row in 0..7) {
            for (col in 0..7) {
                val square = coordsToSquare(col, row)
                val x = col * squareSize
                val y = row * squareSize

                // Base square color
                paint.color = if ((row + col) % 2 == 0) lightSquareColor else darkSquareColor
                canvas.drawRect(x, y, x + squareSize, y + squareSize, paint)

                // Last move highlight
                val lm = lastMove
                if (lm != null && (square == lm.first || square == lm.second)) {
                    paint.color = lastMoveColor
                    canvas.drawRect(x, y, x + squareSize, y + squareSize, paint)
                }

                // Selected square
                if (square == selectedSquare) {
                    paint.color = selectedColor
                    canvas.drawRect(x, y, x + squareSize, y + squareSize, paint)
                }

                // King in check
                if (square == kingInCheck) {
                    paint.color = checkColor
                    canvas.drawRect(x, y, x + squareSize, y + squareSize, paint)
                }

                // Legal move dots
                if (legalMoves.contains(square)) {
                    paint.color = legalMoveColor
                    val cx = x + squareSize / 2
                    val cy = y + squareSize / 2
                    canvas.drawCircle(cx, cy, squareSize * 0.2f, paint)
                }
            }
        }
    }

    private fun drawPieces(canvas: Canvas) {
        for (row in 0..7) {
            for (col in 0..7) {
                val boardRow = if (isFlipped) 7 - row else row
                val boardCol = if (isFlipped) 7 - col else col
                val piece = boardState[boardRow][boardCol]
                if (piece == '.') continue

                val symbol = pieceSymbols[piece] ?: continue
                val x = col * squareSize + squareSize / 2
                val y = row * squareSize + squareSize / 2 - (textPaint.descent() + textPaint.ascent()) / 2

                // Draw shadow for white pieces
                if (piece.isUpperCase()) {
                    textPaint.color = Color.BLACK
                    textPaint.style = Paint.Style.STROKE
                    textPaint.strokeWidth = 3f
                    canvas.drawText(symbol, x, y, textPaint)
                }

                textPaint.color = if (piece.isUpperCase()) Color.WHITE else Color.parseColor("#1a1a1a")
                textPaint.style = Paint.Style.FILL
                canvas.drawText(symbol, x, y, textPaint)
            }
        }
    }

    private fun drawCoordinates(canvas: Canvas) {
        val coordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = squareSize * 0.22f
        }

        for (i in 0..7) {
            val rank = if (isFlipped) i + 1 else 8 - i
            val file = if (isFlipped) 'h' - i else 'a' + i

            coordPaint.color = if (i % 2 == 0) darkSquareColor else lightSquareColor
            canvas.drawText(rank.toString(), 2f, i * squareSize + squareSize * 0.3f, coordPaint)

            coordPaint.color = if ((7 + i) % 2 == 0) lightSquareColor else darkSquareColor
            canvas.drawText(
                file.toString(),
                i * squareSize + squareSize * 0.78f,
                8 * squareSize - 2f,
                coordPaint
            )
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isInteractive) return false

        when (event.action) {
            MotionEvent.ACTION_UP -> {
                val col = (event.x / squareSize).toInt().coerceIn(0, 7)
                val row = (event.y / squareSize).toInt().coerceIn(0, 7)
                val tappedSquare = coordsToSquare(col, row)

                if (selectedSquare == null) {
                    // First tap - select piece
                    val boardRow = if (isFlipped) 7 - row else row
                    val boardCol = if (isFlipped) 7 - col else col
                    if (boardRow < 8 && boardCol < 8 && boardState[boardRow][boardCol] != '.') {
                        selectedSquare = tappedSquare
                        invalidate()
                    }
                } else {
                    val from = selectedSquare!!
                    if (from == tappedSquare) {
                        // Deselect
                        selectedSquare = null
                        legalMoves = emptyList()
                        invalidate()
                    } else {
                        // Make move
                        onMoveListener?.onMove(from, tappedSquare)
                        selectedSquare = null
                        legalMoves = emptyList()
                        invalidate()
                    }
                }
                performClick()
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
