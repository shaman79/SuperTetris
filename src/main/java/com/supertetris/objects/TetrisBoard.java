package com.supertetris.objects;

import com.supertetris.config.GameConfig;
import java.awt.Color;
import java.util.*;

/**
 * Represents a Tetris game board for one player.
 * Handles piece movement, collision detection, line clearing, and garbage.
 */
public class TetrisBoard {
    
    private final int playerId;
    private final int width;
    private final int height;
    private final int bufferHeight;
    private final Color[][] grid; // null = empty, Color = filled
    
    private Tetromino currentPiece;
    private Tetromino heldPiece;
    private boolean canHold;
    
    private double dropTimer;
    private double lockTimer;
    private int lockResets;
    private boolean isLocking;
    private boolean gameOver;
    
    private int pendingGarbage;
    private int lastClearedLines;
    private boolean pieceJustLocked;
    
    // Shared piece generator (same sequence for both players)
    private SharedPieceGenerator pieceGenerator;
    private int pieceIndex;
    
    public TetrisBoard(int playerId) {
        this(playerId, new SharedPieceGenerator());
    }
    
    public TetrisBoard(int playerId, SharedPieceGenerator sharedGenerator) {
        this.playerId = playerId;
        this.width = GameConfig.BOARD_WIDTH;
        this.height = GameConfig.BOARD_HEIGHT;
        this.bufferHeight = GameConfig.BOARD_BUFFER;
        this.grid = new Color[width][height + bufferHeight];
        
        this.pieceGenerator = sharedGenerator;
        this.pieceIndex = 0;
        this.canHold = true;
        this.dropTimer = 0;
        this.lockTimer = 0;
        this.lockResets = 0;
        this.isLocking = false;
        this.gameOver = false;
        this.pendingGarbage = 0;
        this.lastClearedLines = 0;
        this.pieceJustLocked = false;
    }
    
    public void reset() {
        // Clear grid
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height + bufferHeight; y++) {
                grid[x][y] = null;
            }
        }
        
        currentPiece = null;
        heldPiece = null;
        canHold = true;
        dropTimer = 0;
        lockTimer = 0;
        lockResets = 0;
        isLocking = false;
        gameOver = false;
        pendingGarbage = 0;
        lastClearedLines = 0;
        pieceJustLocked = false;
        pieceIndex = 0;
    }
    
    public void setSharedGenerator(SharedPieceGenerator generator) {
        this.pieceGenerator = generator;
        this.pieceIndex = 0;
    }
    
    /**
     * Spawn a new piece.
     */
    public void spawnPiece() {
        if (gameOver) return;
        
        // Process pending garbage before spawning
        if (pendingGarbage > 0) {
            addGarbageLines(pendingGarbage);
            pendingGarbage = 0;
        }
        
        TetrominoType type = pieceGenerator.getPieceAt(pieceIndex);
        pieceIndex++;
        
        currentPiece = new Tetromino(type);
        canHold = true;
        lockTimer = 0;
        lockResets = 0;
        isLocking = false;
        
        // Check if spawn position is valid
        if (!isValidPosition(currentPiece)) {
            gameOver = true;
            currentPiece = null;
        }
    }
    
    /**
     * Update the board state.
     */
    public void update(double deltaTime, double dropInterval) {
        if (gameOver || currentPiece == null) return;
        
        // Check if piece should lock
        if (isLocking) {
            lockTimer += deltaTime * 1000;
            if (lockTimer >= GameConfig.LOCK_DELAY) {
                lockPiece();
                return;
            }
        }
        
        // Auto drop
        dropTimer += deltaTime * 1000;
        if (dropTimer >= dropInterval) {
            dropTimer = 0;
            if (!moveDown()) {
                // Piece can't move down, start lock timer
                if (!isLocking) {
                    isLocking = true;
                    lockTimer = 0;
                }
            } else {
                // Piece moved down, reset lock state if was locking
                if (isLocking) {
                    isLocking = false;
                    lockTimer = 0;
                }
            }
        }
    }
    
    /**
     * Move the current piece left.
     */
    public boolean moveLeft() {
        if (currentPiece == null || gameOver) return false;
        
        Tetromino test = currentPiece.copy();
        test.move(-1, 0);
        
        if (isValidPosition(test)) {
            currentPiece.move(-1, 0);
            resetLockIfNeeded();
            return true;
        }
        return false;
    }
    
    /**
     * Move the current piece right.
     */
    public boolean moveRight() {
        if (currentPiece == null || gameOver) return false;
        
        Tetromino test = currentPiece.copy();
        test.move(1, 0);
        
        if (isValidPosition(test)) {
            currentPiece.move(1, 0);
            resetLockIfNeeded();
            return true;
        }
        return false;
    }
    
    /**
     * Move the current piece down.
     */
    public boolean moveDown() {
        if (currentPiece == null || gameOver) return false;
        
        Tetromino test = currentPiece.copy();
        test.move(0, 1);
        
        if (isValidPosition(test)) {
            currentPiece.move(0, 1);
            return true;
        }
        return false;
    }
    
    /**
     * Soft drop - move down faster.
     */
    public boolean softDrop() {
        return moveDown();
    }
    
    /**
     * Hard drop - instantly drop to bottom.
     */
    public int hardDrop() {
        if (currentPiece == null || gameOver) return 0;
        
        int dropDistance = 0;
        while (moveDown()) {
            dropDistance++;
        }
        
        lockPiece();
        return dropDistance;
    }
    
    /**
     * Rotate the current piece clockwise.
     */
    public boolean rotateClockwise() {
        return rotate(true);
    }
    
    /**
     * Rotate the current piece counter-clockwise.
     */
    public boolean rotateCounterClockwise() {
        return rotate(false);
    }
    
    private boolean rotate(boolean clockwise) {
        if (currentPiece == null || gameOver) return false;
        if (currentPiece.getType() == TetrominoType.O) return true; // O doesn't rotate
        
        Tetromino test = currentPiece.copy();
        test.rotate(clockwise);
        
        // Try basic rotation
        if (isValidPosition(test)) {
            currentPiece.rotate(clockwise);
            resetLockIfNeeded();
            return true;
        }
        
        // Try wall kicks
        int[][] kicks = getWallKicks(currentPiece.getType(), currentPiece.getRotation(), clockwise);
        for (int[] kick : kicks) {
            test.setPosition(currentPiece.getX() + kick[0], currentPiece.getY() + kick[1]);
            if (isValidPosition(test)) {
                currentPiece.rotate(clockwise);
                currentPiece.move(kick[0], kick[1]);
                resetLockIfNeeded();
                return true;
            }
            test.setPosition(currentPiece.getX(), currentPiece.getY());
        }
        
        return false;
    }
    
    /**
     * Hold the current piece.
     */
    public boolean hold() {
        if (currentPiece == null || !canHold || gameOver) return false;
        
        TetrominoType currentType = currentPiece.getType();
        
        if (heldPiece == null) {
            heldPiece = new Tetromino(currentType);
            spawnPiece();
        } else {
            TetrominoType heldType = heldPiece.getType();
            heldPiece = new Tetromino(currentType);
            currentPiece = new Tetromino(heldType);
            
            if (!isValidPosition(currentPiece)) {
                gameOver = true;
                currentPiece = null;
            }
        }
        
        canHold = false;
        return true;
    }
    
    /**
     * Lock the current piece and clear lines.
     */
    private void lockPiece() {
        if (currentPiece == null) return;
        
        // Place piece on grid
        int[][] blocks = currentPiece.getBlockPositions();
        Color color = currentPiece.getColor();
        
        boolean reachedTop = false;
        for (int[] block : blocks) {
            int bx = block[0];
            int by = block[1];
            if (bx >= 0 && bx < width && by >= 0 && by < height + bufferHeight) {
                grid[bx][by] = color;
                // Game over if any block reaches the top visible row
                if (by <= bufferHeight) {
                    reachedTop = true;
                }
            }
        }
        
        currentPiece = null;
        pieceJustLocked = true;
        
        // Game over if piece reached top of visible area
        if (reachedTop) {
            gameOver = true;
            return;
        }
        
        // Clear lines
        lastClearedLines = clearLines();
        
        // Spawn next piece
        spawnPiece();
    }
    
    /**
     * Clear completed lines and return the count.
     */
    private int clearLines() {
        int cleared = 0;
        
        for (int y = height + bufferHeight - 1; y >= 0; y--) {
            boolean full = true;
            for (int x = 0; x < width; x++) {
                if (grid[x][y] == null) {
                    full = false;
                    break;
                }
            }
            
            if (full) {
                cleared++;
                // Move all lines above down
                for (int yy = y; yy > 0; yy--) {
                    for (int x = 0; x < width; x++) {
                        grid[x][yy] = grid[x][yy - 1];
                    }
                }
                // Clear top line
                for (int x = 0; x < width; x++) {
                    grid[x][0] = null;
                }
                y++; // Check this row again
            }
        }
        
        return cleared;
    }
    
    /**
     * Add garbage lines from the bottom.
     */
    private void addGarbageLines(int count) {
        int gapColumn = (int)(Math.random() * width);
        
        for (int i = 0; i < count; i++) {
            // Shift all lines up
            for (int y = 0; y < height + bufferHeight - 1; y++) {
                for (int x = 0; x < width; x++) {
                    grid[x][y] = grid[x][y + 1];
                }
            }
            
            // Add garbage line at bottom
            for (int x = 0; x < width; x++) {
                if (x == gapColumn) {
                    grid[x][height + bufferHeight - 1] = null;
                } else {
                    grid[x][height + bufferHeight - 1] = Color.GRAY;
                }
            }
        }
        
        // Check if current piece is now invalid
        if (currentPiece != null && !isValidPosition(currentPiece)) {
            // Try to push piece up
            for (int i = 0; i < count + 2; i++) {
                currentPiece.move(0, -1);
                if (isValidPosition(currentPiece)) break;
            }
            if (!isValidPosition(currentPiece)) {
                gameOver = true;
            }
        }
    }
    
    /**
     * Queue garbage to be added before next piece spawn.
     */
    public void queueGarbage(int lines) {
        pendingGarbage += lines;
    }
    
    /**
     * Get the ghost piece Y position.
     */
    public int getGhostY() {
        if (currentPiece == null) return 0;
        
        Tetromino ghost = currentPiece.copy();
        while (true) {
            ghost.move(0, 1);
            if (!isValidPosition(ghost)) {
                ghost.move(0, -1);
                break;
            }
        }
        return ghost.getY();
    }
    
    /**
     * Check if a piece position is valid.
     */
    private boolean isValidPosition(Tetromino piece) {
        int[][] blocks = piece.getBlockPositions();
        
        for (int[] block : blocks) {
            int bx = block[0];
            int by = block[1];
            
            // Check bounds
            if (bx < 0 || bx >= width) return false;
            if (by < 0 || by >= height + bufferHeight) return false;
            
            // Check collision with placed blocks
            if (grid[bx][by] != null) return false;
        }
        
        return true;
    }
    
    /**
     * Reset lock timer if piece moved while locking.
     */
    private void resetLockIfNeeded() {
        if (isLocking && lockResets < GameConfig.MAX_LOCK_RESETS) {
            lockTimer = 0;
            lockResets++;
        }
    }
    
    /**
     * Get wall kick offsets for SRS rotation.
     */
    private int[][] getWallKicks(TetrominoType type, int fromRotation, boolean clockwise) {
        // Simplified SRS wall kicks
        if (type == TetrominoType.I) {
            return new int[][] {
                {-2, 0}, {2, 0}, {-1, 0}, {1, 0}, {0, -1}, {0, -2}
            };
        } else {
            return new int[][] {
                {-1, 0}, {1, 0}, {0, -1}, {-1, -1}, {1, -1}
            };
        }
    }
    
    // Getters
    
    public int getPlayerId() {
        return playerId;
    }
    
    public int getWidth() {
        return width;
    }
    
    public int getHeight() {
        return height;
    }
    
    public Color[][] getGrid() {
        return grid;
    }
    
    public Tetromino getCurrentPiece() {
        return currentPiece;
    }
    
    public Tetromino getHeldPiece() {
        return heldPiece;
    }
    
    public List<TetrominoType> getNextPieces() {
        return pieceGenerator.getUpcomingPieces(pieceIndex, 5);
    }
    
    public int getPieceIndex() {
        return pieceIndex;
    }
    
    public boolean isGameOver() {
        return gameOver;
    }
    
    public int getLastClearedLines() {
        return lastClearedLines;
    }
    
    public void clearLastClearedLines() {
        lastClearedLines = 0;
    }
    
    public boolean didPieceJustLock() {
        return pieceJustLocked;
    }
    
    public void clearPieceJustLocked() {
        pieceJustLocked = false;
    }
    
    public int getPendingGarbage() {
        return pendingGarbage;
    }
    
    public boolean canHold() {
        return canHold;
    }
}
