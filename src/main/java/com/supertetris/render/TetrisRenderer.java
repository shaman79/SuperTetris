package com.supertetris.render;

import com.supertetris.config.GameConfig;
import com.supertetris.effects.EffectManager;
import com.supertetris.engine.TetrisEngine;
import com.supertetris.objects.*;

import java.awt.*;
import java.util.List;

/**
 * Handles all game rendering for table-top display.
 * Player 1 sits on left side, Player 2 sits on right side.
 * Boards are rotated to face each player.
 */
public class TetrisRenderer {
    
    private int screenWidth;
    private int screenHeight;
    private int cellSize;
    
    // Board positions
    private int board1X, board1Y;
    private int board2X, board2Y;
    private int boardPixelWidth, boardPixelHeight;
    
    // Fonts
    private Font scoreFont;
    private Font timerFont;
    private Font titleFont;
    private Font countdownFont;
    private Font infoFont;
    private Font smallFont;
    
    // Animation
    private double animTimer = 0;
    
    // TUIO status
    private boolean tuioConnected;
    private int tuioTouchCount;
    
    public TetrisRenderer(int screenWidth, int screenHeight) {
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
        calculateLayout();
        initFonts();
    }
    
    private void calculateLayout() {
        // Table-top layout: Players sit on left and right sides
        // Boards are rotated to face each player
        
        // Calculate cell size based on available space
        // For rotated boards: width becomes height and vice versa
        int halfWidth = screenWidth / 2;
        int maxBoardWidth = halfWidth - 100; // Leave room for HOLD and margins
        int maxBoardHeight = screenHeight - 160; // Leave room for score area
        
        // Board rotates 90°, so physical width uses BOARD_HEIGHT, physical height uses BOARD_WIDTH
        int cellByHeight = maxBoardHeight / GameConfig.BOARD_WIDTH;
        int cellByWidth = maxBoardWidth / GameConfig.BOARD_HEIGHT;
        
        cellSize = Math.min(cellByHeight, cellByWidth);
        cellSize = Math.max(cellSize, 16); // Minimum cell size
        
        GameConfig.CELL_SIZE = cellSize;
        
        // After rotation: visual width = BOARD_HEIGHT cells, visual height = BOARD_WIDTH cells
        boardPixelWidth = GameConfig.BOARD_HEIGHT * cellSize;
        boardPixelHeight = GameConfig.BOARD_WIDTH * cellSize;
        
        // Center boards in each half of screen
        // Board positions are the CENTER point for rotation
        int centerY = screenHeight / 2;
        
        // Player 1 board - left side, centered in left half
        board1X = halfWidth / 2;
        board1Y = centerY;
        
        // Player 2 board - right side, centered in right half
        board2X = halfWidth + halfWidth / 2;
        board2Y = centerY;
    }
    
    private void initFonts() {
        scoreFont = new Font("Arial", Font.BOLD, screenHeight / 30);
        timerFont = new Font("Arial", Font.BOLD, screenHeight / 40);
        titleFont = new Font("Arial", Font.BOLD, screenHeight / 15);
        countdownFont = new Font("Arial", Font.BOLD, screenHeight / 6);
        infoFont = new Font("Arial", Font.PLAIN, 9);
        smallFont = new Font("Arial", Font.PLAIN, 14);
    }
    
    public void setScreenSize(int width, int height) {
        this.screenWidth = width;
        this.screenHeight = height;
        calculateLayout();
        initFonts();
    }
    
    public void setTuioStatus(boolean connected, int touchCount) {
        this.tuioConnected = connected;
        this.tuioTouchCount = touchCount;
    }
    
    public void update(double deltaTime) {
        animTimer += deltaTime;
    }
    
    /**
     * Main render method.
     */
    public void render(Graphics2D g2d, TetrisEngine engine, int width, int height) {
        if (width != screenWidth || height != screenHeight) {
            setScreenSize(width, height);
        }
        
        EffectManager effectManager = engine.getEffectManager();
        
        // Rendering hints
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        
        // Apply screen shake
        double shakeX = effectManager.getShakeOffsetX();
        double shakeY = effectManager.getShakeOffsetY();
        if (shakeX != 0 || shakeY != 0) {
            g2d.translate(shakeX, shakeY);
        }
        
        // Draw background
        renderBackground(g2d);
        
        // Draw center divider
        renderDivider(g2d);
        
        // Draw both boards with table-top rotation
        // Player 1: rotated 90° CW (faces left side of screen)
        renderBoardRotated(g2d, engine.getBoard1(), board1X, board1Y, engine.getPlayer1(), 1);
        
        // Player 2: rotated 90° CCW (faces right side of screen)
        renderBoardRotated(g2d, engine.getBoard2(), board2X, board2Y, engine.getPlayer2(), 2);
        
        // Draw effects
        effectManager.render(g2d);
        
        // Draw UI
        renderUI(g2d, engine);
        
        // State-specific overlays
        switch (engine.getState()) {
            case WAITING -> renderWaitingOverlay(g2d);
            case COUNTDOWN -> renderCountdown(g2d, engine.getCountdownValue());
            case ROUND_END -> renderRoundEnd(g2d, engine);
            case GAME_OVER -> renderGameOver(g2d, engine);
            default -> {}
        }
        
        // Debug info
        if (GameConfig.TUIO_DEBUG) {
            renderDebugInfo(g2d);
        }
        
        // Remove shake transform
        if (shakeX != 0 || shakeY != 0) {
            g2d.translate(-shakeX, -shakeY);
        }
    }
    
    private void renderBackground(Graphics2D g2d) {
        GradientPaint gradient = new GradientPaint(
            0, 0, GameConfig.BACKGROUND_TOP,
            0, screenHeight, GameConfig.BACKGROUND_BOTTOM
        );
        g2d.setPaint(gradient);
        g2d.fillRect(0, 0, screenWidth, screenHeight);
    }
    
    private void renderDivider(Graphics2D g2d) {
        int x = screenWidth / 2;
        
        // Glowing divider line
        g2d.setColor(new Color(255, 255, 255, 40));
        g2d.setStroke(new BasicStroke(8));
        g2d.drawLine(x, 0, x, screenHeight);
        
        g2d.setColor(new Color(255, 255, 255, 80));
        g2d.setStroke(new BasicStroke(4));
        g2d.drawLine(x, 0, x, screenHeight);
        
        g2d.setColor(new Color(255, 255, 255, 150));
        g2d.setStroke(new BasicStroke(2));
        g2d.drawLine(x, 0, x, screenHeight);
    }
    
    /**
     * Render a board with table-top rotation.
     * Player 1 (left): 90° CW rotation
     * Player 2 (right): 90° CCW rotation
     */
    private void renderBoardRotated(Graphics2D g2d, TetrisBoard board, int centerX, int centerY, Player player, int playerId) {
        Graphics2D g = (Graphics2D) g2d.create();
        
        // Apply rotation around center point
        g.translate(centerX, centerY);
        if (playerId == 1) {
            g.rotate(Math.PI / 2); // 90° CW - Player 1 sits on left
        } else {
            g.rotate(-Math.PI / 2); // 90° CCW - Player 2 sits on right
        }
        
        // Board logical dimensions (before rotation)
        int boardLogicalWidth = GameConfig.BOARD_WIDTH * cellSize;
        int boardLogicalHeight = GameConfig.BOARD_HEIGHT * cellSize;
        
        // Draw from top-left corner relative to center
        int boardX = -boardLogicalWidth / 2;
        int boardY = -boardLogicalHeight / 2;
        
        Color playerColor = playerId == 1 ? GameConfig.PLAYER1_COLOR : GameConfig.PLAYER2_COLOR;
        
        // Draw board background
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(boardX - 2, boardY - 2, boardLogicalWidth + 4, boardLogicalHeight + 4);
        
        // Draw border with player color
        g.setColor(playerColor);
        g.setStroke(new BasicStroke(3));
        g.drawRect(boardX - 2, boardY - 2, boardLogicalWidth + 4, boardLogicalHeight + 4);
        
        // Draw grid lines
        g.setColor(GameConfig.GRID_COLOR);
        g.setStroke(new BasicStroke(1));
        for (int x = 0; x <= GameConfig.BOARD_WIDTH; x++) {
            int px = boardX + x * cellSize;
            g.drawLine(px, boardY, px, boardY + boardLogicalHeight);
        }
        for (int y = 0; y <= GameConfig.BOARD_HEIGHT; y++) {
            int py = boardY + y * cellSize;
            g.drawLine(boardX, py, boardX + boardLogicalWidth, py);
        }
        
        // Draw placed blocks
        Color[][] grid = board.getGrid();
        for (int x = 0; x < board.getWidth(); x++) {
            for (int y = GameConfig.BOARD_BUFFER; y < board.getHeight() + GameConfig.BOARD_BUFFER; y++) {
                if (grid[x][y] != null) {
                    int py = y - GameConfig.BOARD_BUFFER;
                    int px = boardX + x * cellSize;
                    int screenY = boardY + py * cellSize;
                    Tetromino.drawBlock(g, px, screenY, cellSize, grid[x][y], false);
                }
            }
        }
        
        // Draw ghost piece
        Tetromino current = board.getCurrentPiece();
        if (current != null) {
            int ghostY = board.getGhostY();
            current.renderGhost(g, ghostY - GameConfig.BOARD_BUFFER, boardX, boardY, cellSize);
        }
        
        // Draw current piece
        if (current != null) {
            int[][] blocks = current.getBlockPositions();
            for (int[] block : blocks) {
                int bx = block[0];
                int by = block[1] - GameConfig.BOARD_BUFFER;
                if (by >= 0) {
                    int px = boardX + bx * cellSize;
                    int py = boardY + by * cellSize;
                    Tetromino.drawBlock(g, px, py, cellSize, current.getColor(), false);
                }
            }
        }
        
        // Draw pending garbage indicator
        int pendingGarbage = board.getPendingGarbage();
        if (pendingGarbage > 0) {
            int indicatorHeight = Math.min(pendingGarbage, GameConfig.BOARD_HEIGHT) * cellSize;
            g.setColor(new Color(255, 0, 0, 100));
            g.fillRect(boardX - 10, boardY + boardLogicalHeight - indicatorHeight, 8, indicatorHeight);
        }
        
        // Draw held piece (to the left of the board in rotated space)
        renderHeldPieceRotated(g, board, boardX - 80, boardY);
        
        // Draw player info (above the board in rotated space)
        renderPlayerInfoRotated(g, player, boardX, boardY - 80, boardLogicalWidth);
        
        g.dispose();
    }
    
    private void renderBoard(Graphics2D g2d, TetrisBoard board, int boardX, int boardY, Player player) {
        Color playerColor = player.getId() == 1 ? GameConfig.PLAYER1_COLOR : GameConfig.PLAYER2_COLOR;
        
        // Draw board background
        g2d.setColor(new Color(0, 0, 0, 150));
        g2d.fillRect(boardX - 2, boardY - 2, boardPixelWidth + 4, boardPixelHeight + 4);
        
        // Draw border with player color
        g2d.setColor(playerColor);
        g2d.setStroke(new BasicStroke(3));
        g2d.drawRect(boardX - 2, boardY - 2, boardPixelWidth + 4, boardPixelHeight + 4);
        
        // Draw grid lines
        g2d.setColor(GameConfig.GRID_COLOR);
        g2d.setStroke(new BasicStroke(1));
        for (int x = 0; x <= GameConfig.BOARD_WIDTH; x++) {
            int px = boardX + x * cellSize;
            g2d.drawLine(px, boardY, px, boardY + boardPixelHeight);
        }
        for (int y = 0; y <= GameConfig.BOARD_HEIGHT; y++) {
            int py = boardY + y * cellSize;
            g2d.drawLine(boardX, py, boardX + boardPixelWidth, py);
        }
        
        // Draw placed blocks
        Color[][] grid = board.getGrid();
        for (int x = 0; x < board.getWidth(); x++) {
            for (int y = GameConfig.BOARD_BUFFER; y < board.getHeight() + GameConfig.BOARD_BUFFER; y++) {
                if (grid[x][y] != null) {
                    int py = y - GameConfig.BOARD_BUFFER;
                    int px = boardX + x * cellSize;
                    int screenY = boardY + py * cellSize;
                    Tetromino.drawBlock(g2d, px, screenY, cellSize, grid[x][y], false);
                }
            }
        }
        
        // Draw ghost piece
        Tetromino current = board.getCurrentPiece();
        if (current != null) {
            int ghostY = board.getGhostY();
            current.renderGhost(g2d, ghostY - GameConfig.BOARD_BUFFER, boardX, boardY, cellSize);
        }
        
        // Draw current piece
        if (current != null) {
            int[][] blocks = current.getBlockPositions();
            for (int[] block : blocks) {
                int bx = block[0];
                int by = block[1] - GameConfig.BOARD_BUFFER;
                if (by >= 0) {
                    int px = boardX + bx * cellSize;
                    int py = boardY + by * cellSize;
                    Tetromino.drawBlock(g2d, px, py, cellSize, current.getColor(), false);
                }
            }
        }
        
        // Draw pending garbage indicator
        int pendingGarbage = board.getPendingGarbage();
        if (pendingGarbage > 0) {
            int indicatorHeight = Math.min(pendingGarbage, GameConfig.BOARD_HEIGHT) * cellSize;
            g2d.setColor(new Color(255, 0, 0, 100));
            g2d.fillRect(boardX - 10, boardY + boardPixelHeight - indicatorHeight, 8, indicatorHeight);
        }
        
        // Draw held piece
        renderHeldPiece(g2d, board, boardX - 80, boardY);
        
        // Draw score
        renderPlayerInfo(g2d, player, boardX, boardY - 60, boardPixelWidth);
    }
    
    private void renderNextPieces(Graphics2D g2d, TetrisBoard board, int x, int y) {
        g2d.setFont(smallFont);
        g2d.setColor(Color.WHITE);
        g2d.drawString("NEXT", x, y - 5);
        
        List<TetrominoType> nextPieces = board.getNextPieces();
        int offsetY = y;
        int previewSize = cellSize - 4;
        
        int count = 0;
        for (TetrominoType type : nextPieces) {
            if (count >= 3) break;
            
            Tetromino preview = new Tetromino(type);
            int[][] blocks = preview.getLocalBlocks();
            
            for (int[] block : blocks) {
                int px = x + block[0] * previewSize;
                int py = offsetY + block[1] * previewSize;
                Tetromino.drawBlock(g2d, px, py, previewSize, type.getColor(), false);
            }
            
            offsetY += (type.getSize() + 1) * previewSize;
            count++;
        }
    }
    
    private void renderHeldPiece(Graphics2D g2d, TetrisBoard board, int x, int y) {
        g2d.setFont(smallFont);
        g2d.setColor(Color.WHITE);
        g2d.drawString("HOLD", x, y - 5);
        
        Tetromino held = board.getHeldPiece();
        if (held != null) {
            int previewSize = cellSize - 4;
            int[][] blocks = held.getLocalBlocks();
            
            Color color = board.canHold() ? held.getColor() : 
                new Color(held.getColor().getRed(), held.getColor().getGreen(), 
                         held.getColor().getBlue(), 100);
            
            for (int[] block : blocks) {
                int px = x + block[0] * previewSize;
                int py = y + block[1] * previewSize;
                Tetromino.drawBlock(g2d, px, py, previewSize, color, false);
            }
        }
    }
    
    private void renderPlayerInfo(Graphics2D g2d, Player player, int x, int y, int width) {
        Color playerColor = player.getId() == 1 ? GameConfig.PLAYER1_COLOR : GameConfig.PLAYER2_COLOR;
        
        // Player name
        g2d.setFont(timerFont);
        g2d.setColor(playerColor);
        g2d.drawString(player.getName(), x, y);
        
        // Score
        g2d.setFont(scoreFont);
        g2d.setColor(Color.WHITE);
        String scoreStr = String.format("%,d", player.getScore());
        g2d.drawString(scoreStr, x, y + 35);
        
        // Level and lines
        g2d.setFont(smallFont);
        g2d.setColor(new Color(200, 200, 200));
        g2d.drawString("LVL " + player.getLevel() + "  LINES " + player.getLines(), x + width - 100, y);
        
        // Rounds won
        int rounds = player.getRoundsWon();
        for (int i = 0; i < GameConfig.TOTAL_ROUNDS; i++) {
            int dotX = x + width - 30 + i * 15;
            if (i < rounds) {
                g2d.setColor(Color.YELLOW);
            } else {
                g2d.setColor(new Color(80, 80, 80));
            }
            g2d.fillOval(dotX, y + 25, 10, 10);
        }
    }
    
    // ========================================
    // Rotated rendering methods (for table-top)
    // ========================================
    
    private void renderNextPiecesRotated(Graphics2D g, TetrisBoard board, int x, int y) {
        g.setFont(smallFont);
        g.setColor(Color.WHITE);
        g.drawString("NEXT", x, y - 5);
        
        List<TetrominoType> nextPieces = board.getNextPieces();
        int offsetY = y;
        int previewSize = cellSize - 4;
        
        int count = 0;
        for (TetrominoType type : nextPieces) {
            if (count >= 3) break;
            
            Tetromino preview = new Tetromino(type);
            int[][] blocks = preview.getLocalBlocks();
            
            for (int[] block : blocks) {
                int px = x + block[0] * previewSize;
                int py = offsetY + block[1] * previewSize;
                Tetromino.drawBlock(g, px, py, previewSize, type.getColor(), false);
            }
            
            offsetY += (type.getSize() + 1) * previewSize;
            count++;
        }
    }
    
    private void renderHeldPieceRotated(Graphics2D g, TetrisBoard board, int x, int y) {
        g.setFont(smallFont);
        g.setColor(Color.WHITE);
        g.drawString("HOLD", x, y - 5);
        
        Tetromino held = board.getHeldPiece();
        if (held != null) {
            int previewSize = cellSize - 4;
            int[][] blocks = held.getLocalBlocks();
            
            Color color = board.canHold() ? held.getColor() : 
                new Color(held.getColor().getRed(), held.getColor().getGreen(), 
                         held.getColor().getBlue(), 100);
            
            for (int[] block : blocks) {
                int px = x + block[0] * previewSize;
                int py = y + block[1] * previewSize;
                Tetromino.drawBlock(g, px, py, previewSize, color, false);
            }
        }
    }
    
    private void renderPlayerInfoRotated(Graphics2D g, Player player, int x, int y, int width) {
        Color playerColor = player.getId() == 1 ? GameConfig.PLAYER1_COLOR : GameConfig.PLAYER2_COLOR;
        
        // Player name - smaller font, positioned at the edge
        g.setFont(smallFont);
        g.setColor(playerColor);
        // Move name more to the side (past the board edge)
        int nameX = x - 100;
        g.drawString(player.getName(), nameX, y-40);
        
        // Score
        g.setFont(timerFont);
        g.setColor(Color.WHITE);
        String scoreStr = String.format("%,d", player.getScore());
        g.drawString(scoreStr, nameX, y + 15);
        
        // Level and lines
        g.setFont(smallFont);
        g.setColor(new Color(200, 200, 200));
        g.drawString("LVL " + player.getLevel() + "  LINES " + player.getLines(), nameX, y + 45);
    }
    
    private void renderUI(Graphics2D g2d, TetrisEngine engine) {
        // Timer in center
        if (engine.getState() == TetrisEngine.GameState.PLAYING && GameConfig.ROUND_DURATION_SECONDS > 0) {
            int seconds = (int) engine.getRoundTimer();
            int minutes = seconds / 60;
            seconds = seconds % 60;
            String timer = String.format("%d:%02d", minutes, seconds);
            
            g2d.setFont(timerFont);
            FontMetrics fm = g2d.getFontMetrics();
            int timerWidth = fm.stringWidth(timer);
            
            g2d.setColor(Color.WHITE);
            g2d.drawString(timer, screenWidth / 2 - timerWidth / 2, 40);
            
            // Round indicator
            String round = "ROUND " + engine.getCurrentRound() + "/" + GameConfig.TOTAL_ROUNDS;
            g2d.setFont(smallFont);
            fm = g2d.getFontMetrics();
            int roundWidth = fm.stringWidth(round);
            g2d.setColor(new Color(150, 150, 150));
            g2d.drawString(round, screenWidth / 2 - roundWidth / 2, 60);
        }
    }
    
    private void renderWaitingOverlay(Graphics2D g2d) {
        // Semi-transparent overlay
        g2d.setColor(new Color(0, 0, 0, 180));
        g2d.fillRect(0, 0, screenWidth, screenHeight);
        
        // Title
        g2d.setFont(titleFont);
        g2d.setColor(Color.WHITE);
        String title = "SUPER TETRIS";
        FontMetrics fm = g2d.getFontMetrics();
        int titleWidth = fm.stringWidth(title);
        g2d.drawString(title, screenWidth / 2 - titleWidth / 2, screenHeight / 2 - 50);
        
        // Instructions
        g2d.setFont(timerFont);
        double pulse = 0.5 + 0.5 * Math.sin(animTimer * 4);
        g2d.setColor(new Color(255, 255, 255, (int)(pulse * 255)));
        String start = "TOUCH TO START";
        fm = g2d.getFontMetrics();
        int startWidth = fm.stringWidth(start);
        g2d.drawString(start, screenWidth / 2 - startWidth / 2, screenHeight / 2 + 50);
        
        // Controls
        g2d.setFont(smallFont);
        g2d.setColor(new Color(150, 150, 150));
        String controls = "TAP: Rotate | SWIPE: Move | SWIPE DOWN: Drop";
        fm = g2d.getFontMetrics();
        int controlsWidth = fm.stringWidth(controls);
        g2d.drawString(controls, screenWidth / 2 - controlsWidth / 2, screenHeight / 2 + 100);
    }
    
    private void renderCountdown(Graphics2D g2d, int value) {
        g2d.setFont(countdownFont);
        g2d.setColor(Color.WHITE);
        String text = value > 0 ? String.valueOf(value) : "GO!";
        FontMetrics fm = g2d.getFontMetrics();
        int textWidth = fm.stringWidth(text);
        
        // Animate scale
        double scale = 1 + 0.2 * Math.sin(animTimer * 10);
        
        Graphics2D g = (Graphics2D) g2d.create();
        g.translate(screenWidth / 2, screenHeight / 2);
        g.scale(scale, scale);
        g.drawString(text, -textWidth / 2, fm.getAscent() / 2);
        g.dispose();
    }
    
    private void renderRoundEnd(Graphics2D g2d, TetrisEngine engine) {
        g2d.setColor(new Color(0, 0, 0, 180));
        g2d.fillRect(0, 0, screenWidth, screenHeight);
        
        g2d.setFont(titleFont);
        g2d.setColor(Color.WHITE);
        
        String result = "ROUND " + engine.getCurrentRound() + " END";
        FontMetrics fm = g2d.getFontMetrics();
        int width = fm.stringWidth(result);
        g2d.drawString(result, screenWidth / 2 - width / 2, screenHeight / 2 - 50);
        
        // Show scores
        g2d.setFont(scoreFont);
        Player p1 = engine.getPlayer1();
        Player p2 = engine.getPlayer2();
        
        g2d.setColor(GameConfig.PLAYER1_COLOR);
        g2d.drawString(p1.getName() + ": " + p1.getScore(), screenWidth / 4 - 100, screenHeight / 2 + 30);
        
        g2d.setColor(GameConfig.PLAYER2_COLOR);
        g2d.drawString(p2.getName() + ": " + p2.getScore(), 3 * screenWidth / 4 - 100, screenHeight / 2 + 30);
    }
    
    private void renderGameOver(Graphics2D g2d, TetrisEngine engine) {
        g2d.setColor(new Color(0, 0, 0, 200));
        g2d.fillRect(0, 0, screenWidth, screenHeight);
        
        g2d.setFont(titleFont);
        g2d.setColor(Color.WHITE);
        
        String gameOver = "GAME OVER";
        FontMetrics fm = g2d.getFontMetrics();
        int width = fm.stringWidth(gameOver);
        g2d.drawString(gameOver, screenWidth / 2 - width / 2, screenHeight / 2 - 80);
        
        // Determine winner
        Player p1 = engine.getPlayer1();
        Player p2 = engine.getPlayer2();
        String winner;
        Color winnerColor;
        
        if (p1.getRoundsWon() > p2.getRoundsWon()) {
            winner = p1.getName() + " WINS!";
            winnerColor = GameConfig.PLAYER1_COLOR;
        } else if (p2.getRoundsWon() > p1.getRoundsWon()) {
            winner = p2.getName() + " WINS!";
            winnerColor = GameConfig.PLAYER2_COLOR;
        } else {
            winner = "TIE!";
            winnerColor = Color.YELLOW;
        }
        
        g2d.setColor(winnerColor);
        width = fm.stringWidth(winner);
        g2d.drawString(winner, screenWidth / 2 - width / 2, screenHeight / 2);
        
        // Final scores
        g2d.setFont(scoreFont);
        g2d.setColor(GameConfig.PLAYER1_COLOR);
        g2d.drawString(p1.getName() + ": " + p1.getRoundsWon() + " rounds", 
                      screenWidth / 4 - 100, screenHeight / 2 + 60);
        
        g2d.setColor(GameConfig.PLAYER2_COLOR);
        g2d.drawString(p2.getName() + ": " + p2.getRoundsWon() + " rounds", 
                      3 * screenWidth / 4 - 100, screenHeight / 2 + 60);
        
        // Restart prompt
        g2d.setFont(timerFont);
        double pulse = 0.5 + 0.5 * Math.sin(animTimer * 4);
        g2d.setColor(new Color(255, 255, 255, (int)(pulse * 255)));
        String restart = "TOUCH TO PLAY AGAIN";
        fm = g2d.getFontMetrics();
        width = fm.stringWidth(restart);
        g2d.drawString(restart, screenWidth / 2 - width / 2, screenHeight / 2 + 120);
    }
    
    private void renderDebugInfo(Graphics2D g2d) {
        g2d.setFont(infoFont);
        g2d.setColor(Color.GREEN);
        String status = tuioConnected ? "TUIO: Connected (" + tuioTouchCount + " touches)" : "TUIO: Disconnected";
        g2d.drawString(status, 10, screenHeight - 10);
    }
    
    // Getters
    public int getScreenWidth() { return screenWidth; }
    public int getScreenHeight() { return screenHeight; }
    public int getCellSize() { return cellSize; }
}
