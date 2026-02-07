package com.supertetris.objects;

import com.supertetris.config.GameConfig;
import java.awt.*;

/**
 * Represents a falling Tetromino piece.
 */
public class Tetromino {
    
    private TetrominoType type;
    private int x, y; // Position on board (cell coordinates)
    private int rotation; // 0-3
    private boolean locked;
    
    public Tetromino(TetrominoType type) {
        this.type = type;
        this.rotation = 0;
        this.locked = false;
        
        // Start centered at top
        this.x = (GameConfig.BOARD_WIDTH - type.getSize()) / 2;
        this.y = 0;
    }
    
    public Tetromino copy() {
        Tetromino copy = new Tetromino(type);
        copy.x = this.x;
        copy.y = this.y;
        copy.rotation = this.rotation;
        copy.locked = this.locked;
        return copy;
    }
    
    public TetrominoType getType() {
        return type;
    }
    
    public int getX() {
        return x;
    }
    
    public int getY() {
        return y;
    }
    
    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }
    
    public int getRotation() {
        return rotation;
    }
    
    public void setRotation(int rotation) {
        this.rotation = rotation % 4;
        if (this.rotation < 0) this.rotation += 4;
    }
    
    public void rotate(boolean clockwise) {
        if (clockwise) {
            rotation = (rotation + 1) % 4;
        } else {
            rotation = (rotation + 3) % 4;
        }
    }
    
    public void move(int dx, int dy) {
        x += dx;
        y += dy;
    }
    
    public boolean isLocked() {
        return locked;
    }
    
    public void lock() {
        locked = true;
    }
    
    /**
     * Get the block positions relative to the board.
     */
    public int[][] getBlockPositions() {
        int[][] blocks = type.getBlocks(rotation);
        int[][] worldBlocks = new int[4][2];
        for (int i = 0; i < 4; i++) {
            worldBlocks[i][0] = x + blocks[i][0];
            worldBlocks[i][1] = y + blocks[i][1];
        }
        return worldBlocks;
    }
    
    /**
     * Get the block positions in local space.
     */
    public int[][] getLocalBlocks() {
        return type.getBlocks(rotation);
    }
    
    public Color getColor() {
        return type.getColor();
    }
    
    /**
     * Render the piece at a given position (for preview, next piece display, etc.)
     */
    public void render(Graphics2D g2d, int offsetX, int offsetY, int cellSize) {
        int[][] blocks = getLocalBlocks();
        Color color = getColor();
        
        for (int[] block : blocks) {
            int px = offsetX + block[0] * cellSize;
            int py = offsetY + block[1] * cellSize;
            
            drawBlock(g2d, px, py, cellSize, color, false);
        }
    }
    
    /**
     * Render as ghost piece.
     */
    public void renderGhost(Graphics2D g2d, int ghostY, int offsetX, int offsetY, int cellSize) {
        int[][] blocks = type.getBlocks(rotation);
        Color color = new Color(
            getColor().getRed(),
            getColor().getGreen(),
            getColor().getBlue(),
            GameConfig.GHOST_ALPHA
        );
        
        for (int[] block : blocks) {
            int px = offsetX + (x + block[0]) * cellSize;
            int py = offsetY + (ghostY + block[1]) * cellSize;
            
            drawBlock(g2d, px, py, cellSize, color, true);
        }
    }
    
    /**
     * Draw a single block with a 3D effect.
     */
    public static void drawBlock(Graphics2D g2d, int px, int py, int cellSize, Color color, boolean ghost) {
        int margin = 1;
        int innerSize = cellSize - margin * 2;
        
        if (ghost) {
            // Ghost piece - just outline
            g2d.setColor(color);
            g2d.setStroke(new BasicStroke(2));
            g2d.drawRect(px + margin, py + margin, innerSize, innerSize);
        } else {
            // Fill with gradient for 3D effect
            Color lighter = color.brighter();
            Color darker = color.darker();
            
            // Main block
            GradientPaint gradient = new GradientPaint(
                px, py, lighter,
                px + cellSize, py + cellSize, darker
            );
            g2d.setPaint(gradient);
            g2d.fillRect(px + margin, py + margin, innerSize, innerSize);
            
            // Highlight edge (top-left)
            g2d.setColor(new Color(255, 255, 255, 80));
            g2d.drawLine(px + margin, py + margin, px + cellSize - margin, py + margin);
            g2d.drawLine(px + margin, py + margin, px + margin, py + cellSize - margin);
            
            // Shadow edge (bottom-right)
            g2d.setColor(new Color(0, 0, 0, 80));
            g2d.drawLine(px + cellSize - margin, py + margin, px + cellSize - margin, py + cellSize - margin);
            g2d.drawLine(px + margin, py + cellSize - margin, px + cellSize - margin, py + cellSize - margin);
        }
    }
}
