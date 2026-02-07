package com.supertetris.engine;

import com.supertetris.config.GameConfig;
import com.supertetris.effects.EffectManager;
import com.supertetris.input.TouchListener;
import com.supertetris.input.TouchPoint;
import com.supertetris.objects.*;

import java.util.*;

/**
 * Core game engine handling game logic and state management.
 */
public class TetrisEngine implements TouchListener {
    
    public enum GameState {
        WAITING,      // Waiting for players to start
        COUNTDOWN,    // Countdown before round starts
        PLAYING,      // Active gameplay
        ROUND_END,    // Round just ended
        GAME_OVER     // All rounds complete
    }
    
    private GameState state;
    private int currentRound;
    private double roundTimer;
    private double countdownTimer;
    private double roundEndTimer;
    
    private final Player player1;
    private final Player player2;
    private final TetrisBoard board1;
    private final TetrisBoard board2;
    
    private SharedPieceGenerator sharedPieceGenerator;
    
    private final EffectManager effectManager;
    private final List<GameEventListener> listeners;
    
    private int screenWidth;
    private int screenHeight;
    
    // Touch tracking for swipe detection
    private final Map<Long, TouchInfo> touchSessions;
    
    public interface GameEventListener {
        void onStateChanged(GameState newState);
        void onRoundEnd(Player roundWinner, int round);
        void onGameOver(Player winner);
        void onLineClear(int playerId, int lines, int points);
        void onGarbageSent(int fromPlayerId, int lines);
    }
    
    private static class TouchInfo {
        long sessionId;
        float startX, startY;
        float currentX, currentY;
        float lastMoveX, lastMoveY; // Track position for incremental drag
        long startTime;
        int playerId;
        boolean hasMoved; // Track if finger moved significantly
        float accumulatedDrag; // Accumulated drag distance in player-relative coords
        
        TouchInfo(long sessionId, float x, float y, int playerId) {
            this.sessionId = sessionId;
            this.startX = x;
            this.startY = y;
            this.currentX = x;
            this.currentY = y;
            this.lastMoveX = x;
            this.lastMoveY = y;
            this.startTime = System.currentTimeMillis();
            this.playerId = playerId;
            this.hasMoved = false;
            this.accumulatedDrag = 0;
        }
    }
    
    public TetrisEngine(int screenWidth, int screenHeight) {
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
        
        this.player1 = new Player(1, "Player 1");
        this.player2 = new Player(2, "Player 2");
        
        // Create shared piece generator for fair competition
        this.sharedPieceGenerator = new SharedPieceGenerator();
        this.board1 = new TetrisBoard(1, sharedPieceGenerator);
        this.board2 = new TetrisBoard(2, sharedPieceGenerator);
        
        this.effectManager = new EffectManager();
        this.listeners = new ArrayList<>();
        this.touchSessions = new HashMap<>();
        
        this.state = GameState.WAITING;
        this.currentRound = 1;
    }
    
    public void addListener(GameEventListener listener) {
        listeners.add(listener);
    }
    
    public void setScreenSize(int width, int height) {
        this.screenWidth = width;
        this.screenHeight = height;
    }
    
    /**
     * Update game state.
     */
    public void update(double deltaTime) {
        switch (state) {
            case WAITING -> updateWaiting(deltaTime);
            case COUNTDOWN -> updateCountdown(deltaTime);
            case PLAYING -> updatePlaying(deltaTime);
            case ROUND_END -> updateRoundEnd(deltaTime);
            case GAME_OVER -> {}
        }
        
        effectManager.update(deltaTime);
    }
    
    private void updateWaiting(double deltaTime) {
        // Wait for touch to start
    }
    
    private void updateCountdown(double deltaTime) {
        countdownTimer -= deltaTime;
        
        if (countdownTimer <= 0) {
            setState(GameState.PLAYING);
            roundTimer = GameConfig.ROUND_DURATION_SECONDS;
            
            // Spawn initial pieces
            board1.spawnPiece();
            board2.spawnPiece();
        }
    }
    
    private void updatePlaying(double deltaTime) {
        // Update round timer
        if (GameConfig.ROUND_DURATION_SECONDS > 0) {
            roundTimer -= deltaTime;
            if (roundTimer <= 0) {
                endRound();
                return;
            }
        }
        
        // Update speed boosts (decay expired ones)
        player1.updateBoosts(deltaTime);
        player2.updateBoosts(deltaTime);
        
        // Clear piece-just-locked flags (no longer tied to speed penalty)
        if (board1.didPieceJustLock()) {
            board1.clearPieceJustLocked();
        }
        if (board2.didPieceJustLock()) {
            board2.clearPieceJustLocked();
        }
        
        // Calculate drop interval based on level and speed penalty
        double dropInterval1 = calculateDropInterval(player1.getLevel(), player1.getSpeedPenalty());
        double dropInterval2 = calculateDropInterval(player2.getLevel(), player2.getSpeedPenalty());
        
        // Update boards
        board1.update(deltaTime, dropInterval1);
        board2.update(deltaTime, dropInterval2);
        
        // Process line clears
        processLineClears(player1, board1, board2);
        processLineClears(player2, board2, board1);
        
        // Update levels
        updateLevel(player1);
        updateLevel(player2);
        
        // Check for game over
        if (board1.isGameOver() || board2.isGameOver()) {
            endRound();
        }
    }
    
    private void updateRoundEnd(double deltaTime) {
        roundEndTimer -= deltaTime;
        
        if (roundEndTimer <= 0) {
            if (currentRound >= GameConfig.TOTAL_ROUNDS) {
                endGame();
            } else {
                currentRound++;
                startCountdown();
            }
        }
    }
    
    private double calculateDropInterval(int level, double speedPenalty) {
        double interval = GameConfig.INITIAL_DROP_INTERVAL;
        for (int i = 1; i < level; i++) {
            interval *= GameConfig.SPEED_MULTIPLIER;
        }
        // Apply speed penalty - penalty of 1.0 means 2x speed (half interval)
        interval *= (1.0 - speedPenalty * 0.5);
        return Math.max(interval, GameConfig.MIN_DROP_INTERVAL);
    }
    
    private void processLineClears(Player player, TetrisBoard board, TetrisBoard opponentBoard) {
        int cleared = board.getLastClearedLines();
        if (cleared > 0) {
            board.clearLastClearedLines();
            
            // Calculate score
            int basePoints = switch (cleared) {
                case 1 -> GameConfig.POINTS_SINGLE;
                case 2 -> GameConfig.POINTS_DOUBLE;
                case 3 -> GameConfig.POINTS_TRIPLE;
                default -> GameConfig.POINTS_TETRIS;
            };
            
            // Apply level multiplier
            int points = basePoints * player.getLevel();
            
            // Combo bonus
            if (player.getCombo() > 0) {
                points += GameConfig.COMBO_BONUS * player.getCombo() * player.getLevel();
            }
            player.incrementCombo();
            
            // Back-to-back bonus for Tetris
            if (cleared >= 4 && player.wasLastClearTetris()) {
                points = (int)(points * GameConfig.BACK_TO_BACK_BONUS);
            }
            player.setLastClearWasTetris(cleared >= 4);
            
            player.addScore(points);
            player.addLines(cleared);
            
            // Send garbage to opponent
            int garbage = switch (cleared) {
                case 1 -> GameConfig.GARBAGE_SINGLE;
                case 2 -> GameConfig.GARBAGE_DOUBLE;
                case 3 -> GameConfig.GARBAGE_TRIPLE;
                default -> GameConfig.GARBAGE_TETRIS;
            };
            
            if (garbage > 0) {
                opponentBoard.queueGarbage(garbage);
                for (GameEventListener l : listeners) {
                    l.onGarbageSent(player.getId(), garbage);
                }
            }
            
            // Add effect at board center
            effectManager.addLineClearEffect(player.getId(), cleared);
            
            // Notify listeners
            for (GameEventListener l : listeners) {
                l.onLineClear(player.getId(), cleared, points);
            }
        } else if (board.getCurrentPiece() != null) {
            // Piece placed without clear - reset combo
            // Only reset when a new piece spawns after no clear
        }
    }
    
    private void updateLevel(Player player) {
        int newLevel = (player.getLines() / GameConfig.LINES_PER_LEVEL) + 1;
        if (newLevel > player.getLevel()) {
            player.setLevel(newLevel);
        }
    }
    
    /**
     * Start the game.
     */
    public void startGame() {
        player1.resetForNewGame();
        player2.resetForNewGame();
        
        // Create new shared generator for new game (different seed)
        sharedPieceGenerator = new SharedPieceGenerator();
        board1.setSharedGenerator(sharedPieceGenerator);
        board2.setSharedGenerator(sharedPieceGenerator);
        
        board1.reset();
        board2.reset();
        currentRound = 1;
        effectManager.clear();
        startCountdown();
    }
    
    /**
     * Start countdown for new round.
     */
    public void startCountdown() {
        player1.reset();
        player2.reset();
        
        // Create new shared generator for each round
        sharedPieceGenerator = new SharedPieceGenerator();
        board1.setSharedGenerator(sharedPieceGenerator);
        board2.setSharedGenerator(sharedPieceGenerator);
        
        board1.reset();
        board2.reset();
        
        // Skip countdown if set to 0
        if (GameConfig.COUNTDOWN_SECONDS <= 0) {
            setState(GameState.PLAYING);
            roundTimer = GameConfig.ROUND_DURATION_SECONDS;
            board1.spawnPiece();
            board2.spawnPiece();
        } else {
            countdownTimer = GameConfig.COUNTDOWN_SECONDS;
            setState(GameState.COUNTDOWN);
        }
    }
    
    private void endRound() {
        setState(GameState.ROUND_END);
        roundEndTimer = 3.0; // 3 seconds to show results
        
        // Determine winner
        Player winner = null;
        if (board1.isGameOver() && !board2.isGameOver()) {
            winner = player2;
        } else if (board2.isGameOver() && !board1.isGameOver()) {
            winner = player1;
        } else {
            // Both alive or both dead - compare scores
            if (player1.getScore() > player2.getScore()) {
                winner = player1;
            } else if (player2.getScore() > player1.getScore()) {
                winner = player2;
            }
            // else tie - no winner
        }
        
        if (winner != null) {
            winner.winRound();
        }
        
        for (GameEventListener l : listeners) {
            l.onRoundEnd(winner, currentRound);
        }
    }
    
    private void endGame() {
        setState(GameState.GAME_OVER);
        
        Player winner = null;
        if (player1.getRoundsWon() > player2.getRoundsWon()) {
            winner = player1;
        } else if (player2.getRoundsWon() > player1.getRoundsWon()) {
            winner = player2;
        }
        
        for (GameEventListener l : listeners) {
            l.onGameOver(winner);
        }
    }
    
    private void setState(GameState newState) {
        this.state = newState;
        for (GameEventListener l : listeners) {
            l.onStateChanged(newState);
        }
    }
    
    // ========================================
    // Input Handling
    // ========================================
    
    private int getPlayerFromTouch(TouchPoint touch) {
        // Left half = Player 1, Right half = Player 2
        return touch.getX() < 0.5f ? 1 : 2;
    }
    
    private TetrisBoard getBoard(int playerId) {
        return playerId == 1 ? board1 : board2;
    }
    
    @Override
    public void onTouchDown(TouchPoint touch) {
        if (state == GameState.WAITING) {
            startGame();
            return;
        }
        
        if (state != GameState.PLAYING) return;
        
        int playerId = getPlayerFromTouch(touch);
        TouchInfo info = new TouchInfo(touch.getSessionId(), touch.getX(), touch.getY(), playerId);
        touchSessions.put(touch.getSessionId(), info);
    }
    
    @Override
    public void onTouchMove(TouchPoint touch) {
        if (state != GameState.PLAYING) return;
        
        TouchInfo info = touchSessions.get(touch.getSessionId());
        if (info == null) return;
        
        info.currentX = touch.getX();
        info.currentY = touch.getY();
        
        // Calculate incremental drag since last move
        float dx = touch.getX() - info.lastMoveX;
        float dy = touch.getY() - info.lastMoveY;
        
        // Calculate total distance from start to track if user is dragging
        float totalDx = touch.getX() - info.startX;
        float totalDy = touch.getY() - info.startY;
        double totalDistance = Math.sqrt(totalDx * totalDx + totalDy * totalDy);
        
        if (totalDistance > GameConfig.TAP_THRESHOLD) {
            info.hasMoved = true;
        }
        
        // Drag-to-move logic
        // For table-top control: vertical drag (screen up/down) moves piece left/right
        // Horizontal drag toward center is reserved for hard drop detection
        
        TetrisBoard board = getBoard(info.playerId);
        
        // Threshold for one cell movement (in normalized screen coords)
        double cellThreshold = 0.02; // About 1/50 of screen
        
        // Only use vertical drag (dy) for piece movement
        // This leaves horizontal drag free for swipe-down detection
        if (info.playerId == 1) {
            // Player 1 sits on LEFT, looking toward screen center
            info.accumulatedDrag += dy;
        } else {
            // Player 2 sits on RIGHT, looking toward screen center  
            info.accumulatedDrag -= dy;
        }
        
        // Apply moves based on accumulated drag
        while (info.accumulatedDrag >= cellThreshold) {
            board.moveRight();
            info.accumulatedDrag -= cellThreshold;
        }
        while (info.accumulatedDrag <= -cellThreshold) {
            board.moveLeft();
            info.accumulatedDrag += cellThreshold;
        }
        
        info.lastMoveX = touch.getX();
        info.lastMoveY = touch.getY();
    }
    
    @Override
    public void onTouchUp(TouchPoint touch) {
        TouchInfo info = touchSessions.remove(touch.getSessionId());
        if (info == null) return;
        
        if (state == GameState.GAME_OVER) {
            startGame();
            return;
        }
        
        if (state != GameState.PLAYING) return;
        
        TetrisBoard board = getBoard(info.playerId);
        
        // Single tap (no significant movement) = rotate
        if (!info.hasMoved) {
            board.rotateClockwise();
            return;
        }
        
        // Check for swipe-down (toward center) = hard drop
        // Table-top layout: Player 1 on LEFT (swipe right = down), Player 2 on RIGHT (swipe left = down)
        float dx = info.currentX - info.startX;
        float dy = info.currentY - info.startY;
        
        // Swipe toward center threshold (normalized screen coords)
        double swipeThreshold = 0.04; // About 4% of screen
        
        boolean isSwipeDown = false;
        if (info.playerId == 1 && dx < -swipeThreshold && Math.abs(dx) > Math.abs(dy)) {
            // Player 1: swipe LEFT = swipe down (toward their view)
            isSwipeDown = true;
        } else if (info.playerId == 2 && dx > swipeThreshold && Math.abs(dx) > Math.abs(dy)) {
            // Player 2: swipe RIGHT = swipe down (toward their view)
            isSwipeDown = true;
        }
        
        if (isSwipeDown) {
            // Perform hard drop
            int dropDistance = board.hardDrop();
            
            // Bonus points: 2 points per cell dropped
            Player player = (info.playerId == 1) ? player1 : player2;
            Player opponent = (info.playerId == 1) ? player2 : player1;
            player.addScore(dropDistance * 2);
            
            // Apply speed boost to opponent (20% faster for 5 seconds, stacks cumulatively)
            opponent.addSpeedBoost();
        }
    }
    
    @Override
    public void onTouchFrame(java.util.List<TouchPoint> activeTouches) {
        // Not needed for this implementation
    }
    
    // ========================================
    // Keyboard Input (for testing)
    // ========================================
    
    public void onKeyPressed(int keyCode) {
        if (state == GameState.WAITING) {
            startGame();
            return;
        }
        
        if (state == GameState.GAME_OVER) {
            startGame();
            return;
        }
        
        if (state != GameState.PLAYING) return;
        
        switch (keyCode) {
            // Player 1 controls (WASD + Q/E)
            case java.awt.event.KeyEvent.VK_A -> board1.moveLeft();
            case java.awt.event.KeyEvent.VK_D -> board1.moveRight();
            case java.awt.event.KeyEvent.VK_S -> board1.softDrop();
            case java.awt.event.KeyEvent.VK_W -> board1.hardDrop();
            case java.awt.event.KeyEvent.VK_Q -> board1.rotateCounterClockwise();
            case java.awt.event.KeyEvent.VK_E -> board1.rotateClockwise();
            case java.awt.event.KeyEvent.VK_SHIFT -> board1.hold();
            
            // Player 2 controls (Arrow keys + . /)
            case java.awt.event.KeyEvent.VK_LEFT -> board2.moveLeft();
            case java.awt.event.KeyEvent.VK_RIGHT -> board2.moveRight();
            case java.awt.event.KeyEvent.VK_DOWN -> board2.softDrop();
            case java.awt.event.KeyEvent.VK_UP -> board2.hardDrop();
            case java.awt.event.KeyEvent.VK_PERIOD -> board2.rotateCounterClockwise();
            case java.awt.event.KeyEvent.VK_SLASH -> board2.rotateClockwise();
            case java.awt.event.KeyEvent.VK_CONTROL -> board2.hold();
            
            // Debug/test keys
            case java.awt.event.KeyEvent.VK_ESCAPE -> {
                if (state == GameState.PLAYING) {
                    // Pause or quit
                }
            }
        }
    }
    
    public void onKeyReleased(int keyCode) {
        // Handle key release if needed
    }
    
    // ========================================
    // Getters
    // ========================================
    
    public GameState getState() {
        return state;
    }
    
    public int getCurrentRound() {
        return currentRound;
    }
    
    public double getRoundTimer() {
        return roundTimer;
    }
    
    public int getCountdownValue() {
        return (int) Math.ceil(countdownTimer);
    }
    
    public Player getPlayer1() {
        return player1;
    }
    
    public Player getPlayer2() {
        return player2;
    }
    
    public TetrisBoard getBoard1() {
        return board1;
    }
    
    public TetrisBoard getBoard2() {
        return board2;
    }
    
    public EffectManager getEffectManager() {
        return effectManager;
    }
}
