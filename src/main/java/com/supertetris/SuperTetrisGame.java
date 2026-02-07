package com.supertetris;

import com.supertetris.config.GameConfig;
import com.supertetris.engine.TetrisEngine;
import com.supertetris.input.InputSimulator;
import com.supertetris.input.TouchListener;
import com.supertetris.input.TouchManager;
import com.supertetris.input.TouchPoint;
import com.supertetris.objects.Player;
import com.supertetris.render.TetrisRenderer;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferStrategy;
import java.util.List;

/**
 * Main game class for SuperTetris using Canvas with BufferStrategy
 * for high-performance active rendering with page flipping.
 * 
 * Designed for MultiTaction MT553 (55" 1920x1080 multitouch display)
 * using TUIO protocol for touch input.
 */
public class SuperTetrisGame extends Canvas implements Runnable,
        InputSimulator.KeyboardListener, TetrisEngine.GameEventListener, TouchListener {
    
    private static final String TITLE = "Super Tetris";
    private static final int NUM_BUFFERS = 2;
    
    // Window
    private Frame frame;
    private boolean fullscreen;
    private GraphicsDevice graphicsDevice;
    
    // Game state
    private boolean running;
    private Thread gameThread;
    private BufferStrategy bufferStrategy;
    
    // Subsystems
    private TetrisEngine engine;
    private TetrisRenderer renderer;
    private TouchManager touchManager;
    private InputSimulator inputSimulator;
    
    // Screen dimensions
    private int screenWidth;
    private int screenHeight;
    
    // Performance tracking
    private int fps;
    private int ups;
    private double avgFrameTime = 0;
    
    public SuperTetrisGame() {
        this.fullscreen = GameConfig.FULLSCREEN;
        
        // Get actual screen size
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        GraphicsDevice gd = ge.getDefaultScreenDevice();
        DisplayMode dm = gd.getDisplayMode();
        this.screenWidth = dm.getWidth();
        this.screenHeight = dm.getHeight();
        
        // Canvas settings
        setBackground(Color.BLACK);
        setIgnoreRepaint(true);
    }
    
    /**
     * Initialize all game systems.
     */
    public void init() {
        System.out.println("Initializing SuperTetris...");
        
        // Create window
        createWindow();
        
        // Wait for buffer strategy
        BufferStrategy bs = null;
        for (int i = 0; i < 10 && bs == null; i++) {
            try {
                createBufferStrategy(NUM_BUFFERS);
                bs = getBufferStrategy();
                Thread.sleep(100);
            } catch (InterruptedException e) {
                return;
            }
        }
        
        if (bs == null) {
            System.err.println("Failed to create BufferStrategy!");
            System.exit(1);
        }
        
        bufferStrategy = bs;
        
        // Initialize subsystems
        engine = new TetrisEngine(screenWidth, screenHeight);
        engine.addListener(this);
        
        renderer = new TetrisRenderer(screenWidth, screenHeight);
        
        // Setup TUIO touch input
        touchManager = new TouchManager();
        touchManager.addListener(engine);
        touchManager.addListener(this);
        
        boolean tuioConnected = touchManager.connect();
        System.out.println("TUIO connection: " + (tuioConnected ? "SUCCESS" : "FAILED"));
        
        // Setup mouse/keyboard input for testing
        inputSimulator = new InputSimulator(screenWidth, screenHeight);
        inputSimulator.attachTo(this);
        inputSimulator.addTouchListener(engine);
        inputSimulator.addTouchListener(this);
        inputSimulator.addKeyListener(this);
        
        requestFocus();
        
        System.out.println("SuperTetris initialized!");
        System.out.println("Screen: " + screenWidth + "x" + screenHeight);
        System.out.println("Press any key or touch to start...");
    }
    
    private void createWindow() {
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        graphicsDevice = ge.getDefaultScreenDevice();
        
        frame = new Frame(TITLE);
        frame.setUndecorated(true);
        frame.setIgnoreRepaint(true);
        frame.add(this);
        
        if (fullscreen && graphicsDevice.isFullScreenSupported()) {
            frame.setResizable(false);
            graphicsDevice.setFullScreenWindow(frame);
            
            // Use frame bounds for actual fullscreen size (handles HiDPI correctly)
            java.awt.Rectangle bounds = frame.getBounds();
            screenWidth = bounds.width;
            screenHeight = bounds.height;
        } else {
            if (!fullscreen) {
                screenWidth = GameConfig.DISPLAY_WIDTH;
                screenHeight = GameConfig.DISPLAY_HEIGHT;
            }
            frame.setSize(screenWidth, screenHeight);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        }
        
        setSize(screenWidth, screenHeight);
        
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                stop();
                System.exit(0);
            }
        });
    }
    
    /**
     * Start the game loop.
     */
    public synchronized void start() {
        if (running) return;
        
        running = true;
        gameThread = new Thread(this, "GameThread");
        gameThread.start();
    }
    
    /**
     * Stop the game loop.
     */
    public synchronized void stop() {
        if (!running) return;
        
        running = false;
        
        if (touchManager != null) {
            touchManager.disconnect();
        }
        
        try {
            gameThread.join(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    @Override
    public void run() {
        final double targetTime = 1_000_000_000.0 / GameConfig.TARGET_FPS;
        long lastTime = System.nanoTime();
        long timer = System.currentTimeMillis();
        double delta = 0;
        int frames = 0;
        int updates = 0;
        
        while (running) {
            long now = System.nanoTime();
            delta += (now - lastTime) / targetTime;
            lastTime = now;
            
            boolean shouldRender = false;
            
            while (delta >= 1) {
                double deltaTime = 1.0 / GameConfig.TARGET_FPS;
                update(deltaTime);
                updates++;
                delta--;
                shouldRender = true;
            }
            
            if (shouldRender) {
                render();
                frames++;
            }
            
            // Performance stats
            if (System.currentTimeMillis() - timer >= 1000) {
                timer = System.currentTimeMillis();
                fps = frames;
                ups = updates;
                frames = 0;
                updates = 0;
                
                if (GameConfig.TUIO_DEBUG) {
                    System.out.println("FPS: " + fps + " | UPS: " + ups);
                }
            }
            
            // Sleep to prevent CPU spinning
            try {
                Thread.sleep(1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
    
    private void update(double deltaTime) {
        engine.update(deltaTime);
        renderer.update(deltaTime);
        
        // Update TUIO status for renderer
        if (touchManager != null) {
            renderer.setTuioStatus(touchManager.isConnected(), touchManager.getTouchCount());
        }
    }
    
    private void render() {
        if (bufferStrategy == null) return;
        
        // Get actual canvas dimensions (handles HiDPI scaling)
        int canvasWidth = getWidth();
        int canvasHeight = getHeight();
        
        // Update screen size if changed
        if (canvasWidth != screenWidth || canvasHeight != screenHeight) {
            screenWidth = canvasWidth;
            screenHeight = canvasHeight;
            renderer.setScreenSize(screenWidth, screenHeight);
            engine.setScreenSize(screenWidth, screenHeight);
            inputSimulator.setScreenSize(screenWidth, screenHeight);
        }
        
        do {
            do {
                Graphics2D g2d = null;
                try {
                    g2d = (Graphics2D) bufferStrategy.getDrawGraphics();
                    
                    // Clear
                    g2d.setColor(Color.BLACK);
                    g2d.fillRect(0, 0, canvasWidth, canvasHeight);
                    
                    // Render game
                    renderer.render(g2d, engine, canvasWidth, canvasHeight);
                    
                    // FPS counter
                    if (GameConfig.TUIO_DEBUG) {
                        g2d.setColor(Color.GREEN);
                        g2d.setFont(new Font("Monospaced", Font.PLAIN, 12));
                        g2d.drawString("FPS: " + fps + " | UPS: " + ups, 10, 20);
                    }
                    
                } finally {
                    if (g2d != null) {
                        g2d.dispose();
                    }
                }
            } while (bufferStrategy.contentsRestored());
            
            bufferStrategy.show();
            
        } while (bufferStrategy.contentsLost());
        
        Toolkit.getDefaultToolkit().sync();
    }
    
    // ========================================
    // Keyboard Listener
    // ========================================
    
    @Override
    public void onKeyPressed(int keyCode) {
        if (keyCode == KeyEvent.VK_ESCAPE) {
            stop();
            System.exit(0);
        }
        
        if (keyCode == KeyEvent.VK_F11) {
            // Toggle fullscreen
            fullscreen = !fullscreen;
            // Would need to recreate window...
        }
        
        if (keyCode == KeyEvent.VK_F1) {
            GameConfig.TUIO_DEBUG = !GameConfig.TUIO_DEBUG;
        }
        
        engine.onKeyPressed(keyCode);
    }
    
    @Override
    public void onKeyReleased(int keyCode) {
        engine.onKeyReleased(keyCode);
    }
    
    // ========================================
    // Game Event Listener
    // ========================================
    
    @Override
    public void onStateChanged(TetrisEngine.GameState newState) {
        System.out.println("Game state: " + newState);
    }
    
    @Override
    public void onRoundEnd(Player roundWinner, int round) {
        String winnerName = roundWinner != null ? roundWinner.getName() : "TIE";
        System.out.println("Round " + round + " winner: " + winnerName);
    }
    
    @Override
    public void onGameOver(Player winner) {
        String winnerName = winner != null ? winner.getName() : "TIE";
        System.out.println("Game over! Winner: " + winnerName);
    }
    
    @Override
    public void onLineClear(int playerId, int lines, int points) {
        String clearType = switch (lines) {
            case 1 -> "Single";
            case 2 -> "Double";
            case 3 -> "Triple";
            default -> "TETRIS!";
        };
        System.out.println("Player " + playerId + ": " + clearType + " (+" + points + " points)");
    }
    
    @Override
    public void onGarbageSent(int fromPlayerId, int lines) {
        System.out.println("Player " + fromPlayerId + " sent " + lines + " garbage lines!");
    }
    
    // ========================================
    // Touch Listener
    // ========================================
    
    @Override
    public void onTouchDown(TouchPoint touch) {
        // Handled by engine
    }
    
    @Override
    public void onTouchMove(TouchPoint touch) {
        // Handled by engine
    }
    
    @Override
    public void onTouchUp(TouchPoint touch) {
        // Handled by engine
    }
    
    @Override
    public void onTouchFrame(List<TouchPoint> activeTouches) {
        // Handled by engine
    }
    
    // ========================================
    // Main Entry Point
    // ========================================
    
    public static void main(String[] args) {
        // Parse command line arguments
        for (String arg : args) {
            if (arg.equals("--windowed") || arg.equals("-w")) {
                GameConfig.FULLSCREEN = false;
            }
            if (arg.equals("--debug") || arg.equals("-d")) {
                GameConfig.TUIO_DEBUG = true;
            }
            if (arg.startsWith("--tuio-port=")) {
                try {
                    GameConfig.TUIO_PORT = Integer.parseInt(arg.substring(12));
                } catch (NumberFormatException e) {
                    System.err.println("Invalid TUIO port: " + arg);
                }
            }
        }
        
        System.out.println("=================================");
        System.out.println("       SUPER TETRIS BATTLE       ");
        System.out.println("=================================");
        System.out.println();
        System.out.println("Controls:");
        System.out.println("  Touch: TAP to rotate, SWIPE to move");
        System.out.println("  Player 1 (WASD): A/D move, W hard drop, S soft drop, Q/E rotate");
        System.out.println("  Player 2 (Arrows): Left/Right move, Up hard drop, Down soft drop, ./? rotate");
        System.out.println();
        System.out.println("Options: --windowed, --debug, --tuio-port=PORT");
        System.out.println();
        
        SuperTetrisGame game = new SuperTetrisGame();
        game.init();
        game.start();
    }
}
