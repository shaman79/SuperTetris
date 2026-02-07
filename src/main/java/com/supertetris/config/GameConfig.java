package com.supertetris.config;

import java.awt.Color;

/**
 * Configuration class for SuperTetris game.
 * Contains all settings for the MultiTaction display and game parameters.
 */
public class GameConfig {
    
    // ============================================
    // Display Settings (MultiTaction MT553)
    // ============================================
    
    public static final int DISPLAY_WIDTH = 1920;
    public static final int DISPLAY_HEIGHT = 1080;
    public static final double ASPECT_RATIO = (double) DISPLAY_WIDTH / DISPLAY_HEIGHT;
    
    public static boolean FULLSCREEN = true;
    public static boolean VSYNC_ENABLED = true;
    
    // ============================================
    // TUIO Settings
    // ============================================
    
    public static int TUIO_PORT = 3333;
    public static final int MAX_TOUCH_POINTS = 32;
    public static boolean TUIO_DEBUG = false;
    
    // ============================================
    // Game Settings
    // ============================================
    
    public static final int TARGET_FPS = 60;
    public static final long FRAME_TIME_MS = 1000 / TARGET_FPS;
    
    /** Round duration in seconds (0 = unlimited) */
    public static final int ROUND_DURATION_SECONDS = 0; // Unlimited
    
    /** Number of rounds per game */
    public static final int TOTAL_ROUNDS = 1;
    
    /** Countdown before round starts */
    public static final int COUNTDOWN_SECONDS = 0;
    
    // ============================================
    // Tetris Board Settings
    // ============================================
    
    /** Board width in cells */
    public static final int BOARD_WIDTH = 18;
    
    /** Board height in cells */
    public static final int BOARD_HEIGHT = 20;
    
    /** Extra rows above visible area for piece spawn */
    public static final int BOARD_BUFFER = 4;
    
    /** Cell size in pixels (calculated based on screen) */
    public static int CELL_SIZE = 36;
    
    // ============================================
    // Tetris Speed Settings
    // ============================================
    
    /** Initial drop interval in milliseconds */
    public static final double INITIAL_DROP_INTERVAL = 400;
    
    /** Minimum drop interval (fastest) */
    public static final double MIN_DROP_INTERVAL = 80;
    
    /** Speed increase per level (multiplier) */
    public static final double SPEED_MULTIPLIER = 0.85;
    
    /** Lines needed for level up */
    public static final int LINES_PER_LEVEL = 10;
    
    /** Soft drop speed multiplier */
    public static final double SOFT_DROP_MULTIPLIER = 10.0;
    
    /** Lock delay in milliseconds (time before piece locks after landing) */
    public static final double LOCK_DELAY = 500;
    
    /** Maximum lock delay resets */
    public static final int MAX_LOCK_RESETS = 15;
    
    // ============================================
    // Swipe Settings
    // ============================================
    
    /** Minimum swipe distance to register (normalized 0-1) */
    public static final double MIN_SWIPE_DISTANCE = 0.02;
    
    /** Maximum swipe time in seconds */
    public static final double MAX_SWIPE_TIME = 0.3;
    
    /** Touch tap threshold (movement less than this is a tap) */
    public static final double TAP_THRESHOLD = 0.015;
    
    /** Move repeat delay (ms) after initial move */
    public static final double MOVE_REPEAT_DELAY = 100;
    
    // ============================================
    // Scoring
    // ============================================
    
    /** Points per single line clear */
    public static final int POINTS_SINGLE = 100;
    
    /** Points per double line clear */
    public static final int POINTS_DOUBLE = 300;
    
    /** Points per triple line clear */
    public static final int POINTS_TRIPLE = 500;
    
    /** Points per tetris (4 lines) */
    public static final int POINTS_TETRIS = 800;
    
    /** Soft drop points per cell */
    public static final int POINTS_SOFT_DROP = 1;
    
    /** Hard drop points per cell */
    public static final int POINTS_HARD_DROP = 2;
    
    /** Back-to-back bonus multiplier */
    public static final double BACK_TO_BACK_BONUS = 1.5;
    
    /** Combo bonus points (per combo count) */
    public static final int COMBO_BONUS = 50;
    
    // ============================================
    // Garbage/Attack Settings
    // ============================================
    
    /** Lines of garbage to send for single clear */
    public static final int GARBAGE_SINGLE = 0;
    
    /** Lines of garbage to send for double clear */
    public static final int GARBAGE_DOUBLE = 1;
    
    /** Lines of garbage to send for triple clear */
    public static final int GARBAGE_TRIPLE = 2;
    
    /** Lines of garbage to send for tetris */
    public static final int GARBAGE_TETRIS = 4;
    
    /** Perfect clear garbage lines */
    public static final int GARBAGE_PERFECT_CLEAR = 10;
    
    // ============================================
    // Visual Settings
    // ============================================
    
    /** Background gradient top color */
    public static final Color BACKGROUND_TOP = new Color(15, 15, 35);
    
    /** Background gradient bottom color */
    public static final Color BACKGROUND_BOTTOM = new Color(30, 30, 60);
    
    /** Player 1 color scheme */
    public static final Color PLAYER1_COLOR = new Color(0, 180, 255);
    
    /** Player 2 color scheme */
    public static final Color PLAYER2_COLOR = new Color(255, 100, 100);
    
    /** Board border color */
    public static final Color BOARD_BORDER_COLOR = new Color(100, 100, 120);
    
    /** Grid line color */
    public static final Color GRID_COLOR = new Color(40, 40, 60);
    
    /** Ghost piece alpha */
    public static final int GHOST_ALPHA = 80;
    
    // ============================================
    // Tetromino Colors
    // ============================================
    
    public static final Color COLOR_I = new Color(0, 240, 240);   // Cyan
    public static final Color COLOR_O = new Color(240, 240, 0);   // Yellow
    public static final Color COLOR_T = new Color(160, 0, 240);   // Purple
    public static final Color COLOR_S = new Color(0, 240, 0);     // Green
    public static final Color COLOR_Z = new Color(240, 0, 0);     // Red
    public static final Color COLOR_J = new Color(0, 0, 240);     // Blue
    public static final Color COLOR_L = new Color(240, 160, 0);   // Orange
}
