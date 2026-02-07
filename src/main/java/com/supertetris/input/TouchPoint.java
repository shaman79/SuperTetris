package com.supertetris.input;

/**
 * Represents a touch point with normalized coordinates and velocity.
 */
public class TouchPoint {
    
    public enum TouchState {
        DOWN, MOVE, UP
    }
    
    private final long sessionId;
    private final float x;  // Normalized 0-1
    private final float y;  // Normalized 0-1
    private final float velocityX;
    private final float velocityY;
    private final float pressure;
    private final TouchState state;
    
    public TouchPoint(long sessionId, float x, float y, float velocityX, float velocityY, 
                      float pressure, TouchState state) {
        this.sessionId = sessionId;
        this.x = x;
        this.y = y;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.pressure = pressure;
        this.state = state;
    }
    
    public long getSessionId() {
        return sessionId;
    }
    
    public float getX() {
        return x;
    }
    
    public float getY() {
        return y;
    }
    
    public float getVelocityX() {
        return velocityX;
    }
    
    public float getVelocityY() {
        return velocityY;
    }
    
    public float getPressure() {
        return pressure;
    }
    
    public TouchState getState() {
        return state;
    }
    
    /**
     * Check if touch is on Player 1's side (left half).
     */
    public boolean isPlayer1Side() {
        return x < 0.5f;
    }
    
    /**
     * Check if touch is on Player 2's side (right half).
     */
    public boolean isPlayer2Side() {
        return x >= 0.5f;
    }
    
    /**
     * Get screen X coordinate.
     */
    public int getScreenX(int screenWidth) {
        return (int) (x * screenWidth);
    }
    
    /**
     * Get screen Y coordinate.
     */
    public int getScreenY(int screenHeight) {
        return (int) (y * screenHeight);
    }
    
    @Override
    public String toString() {
        return String.format("TouchPoint[id=%d, x=%.3f, y=%.3f, state=%s]", 
                            sessionId, x, y, state);
    }
}
