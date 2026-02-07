package com.supertetris.effects;

import com.supertetris.config.GameConfig;
import java.awt.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Manages all visual effects in the game.
 */
public class EffectManager {
    
    private final List<ParticleEffect> particleEffects;
    private final List<ScorePopup> scorePopups;
    private ScreenShake activeShake;
    
    public EffectManager() {
        this.particleEffects = new ArrayList<>();
        this.scorePopups = new ArrayList<>();
    }
    
    /**
     * Update all effects.
     */
    public void update(double deltaTime) {
        // Update particle effects
        Iterator<ParticleEffect> particleIt = particleEffects.iterator();
        while (particleIt.hasNext()) {
            ParticleEffect effect = particleIt.next();
            effect.update(deltaTime);
            if (effect.isFinished()) {
                particleIt.remove();
            }
        }
        
        // Update score popups
        Iterator<ScorePopup> popupIt = scorePopups.iterator();
        while (popupIt.hasNext()) {
            ScorePopup popup = popupIt.next();
            popup.update(deltaTime);
            if (!popup.isAlive()) {
                popupIt.remove();
            }
        }
        
        // Update screen shake
        if (activeShake != null) {
            activeShake.update(deltaTime);
            if (activeShake.isFinished()) {
                activeShake = null;
            }
        }
    }
    
    /**
     * Render all effects.
     */
    public void render(Graphics2D g2d) {
        // Render particle effects
        for (ParticleEffect effect : particleEffects) {
            effect.render(g2d);
        }
        
        // Render score popups
        for (ScorePopup popup : scorePopups) {
            popup.render(g2d);
        }
    }
    
    /**
     * Add a line clear effect.
     */
    public void addLineClearEffect(int playerId, int lines) {
        Color color = playerId == 1 ? GameConfig.PLAYER1_COLOR : GameConfig.PLAYER2_COLOR;
        
        // Trigger screen shake for big clears
        if (lines >= 4) {
            activeShake = new ScreenShake(15, 0.5);
        } else if (lines >= 2) {
            activeShake = new ScreenShake(5, 0.2);
        }
    }
    
    /**
     * Add a score popup.
     */
    public void addScorePopup(double x, double y, int score) {
        scorePopups.add(new ScorePopup(x, y, "+" + score, Color.WHITE));
    }
    
    /**
     * Add a text popup.
     */
    public void addTextPopup(double x, double y, String text, Color color) {
        scorePopups.add(new ScorePopup(x, y, text, color));
    }
    
    /**
     * Get current screen shake offset.
     */
    public double getShakeOffsetX() {
        return activeShake != null ? activeShake.getOffsetX() : 0;
    }
    
    public double getShakeOffsetY() {
        return activeShake != null ? activeShake.getOffsetY() : 0;
    }
    
    /**
     * Clear all effects.
     */
    public void clear() {
        particleEffects.clear();
        scorePopups.clear();
        activeShake = null;
    }
    
    // ========================================
    // Inner Classes
    // ========================================
    
    /**
     * Base class for particle effects.
     */
    public static abstract class ParticleEffect {
        protected double x, y;
        protected double lifetime;
        protected double elapsed;
        
        public ParticleEffect(double x, double y, double lifetime) {
            this.x = x;
            this.y = y;
            this.lifetime = lifetime;
            this.elapsed = 0;
        }
        
        public void update(double deltaTime) {
            elapsed += deltaTime;
        }
        
        public boolean isFinished() {
            return elapsed >= lifetime;
        }
        
        public abstract void render(Graphics2D g2d);
    }
    
    /**
     * Score/text popup effect.
     */
    public static class ScorePopup {
        private double x, y;
        private String text;
        private Color color;
        private double lifetime = 1.0;
        private double elapsed = 0;
        
        public ScorePopup(double x, double y, String text, Color color) {
            this.x = x;
            this.y = y;
            this.text = text;
            this.color = color;
        }
        
        public void update(double deltaTime) {
            elapsed += deltaTime;
            y -= 50 * deltaTime; // Float upward
        }
        
        public boolean isAlive() {
            return elapsed < lifetime;
        }
        
        public void render(Graphics2D g2d) {
            float alpha = (float) Math.max(0, 1 - elapsed / lifetime);
            Color c = new Color(color.getRed(), color.getGreen(), color.getBlue(), (int)(alpha * 255));
            
            g2d.setFont(new Font("Arial", Font.BOLD, 24));
            g2d.setColor(c);
            g2d.drawString(text, (int) x, (int) y);
        }
    }
    
    /**
     * Screen shake effect.
     */
    public static class ScreenShake {
        private double intensity;
        private double duration;
        private double elapsed;
        private double offsetX, offsetY;
        
        public ScreenShake(double intensity, double duration) {
            this.intensity = intensity;
            this.duration = duration;
            this.elapsed = 0;
        }
        
        public void update(double deltaTime) {
            elapsed += deltaTime;
            
            double progress = elapsed / duration;
            double currentIntensity = intensity * (1 - progress);
            
            offsetX = (Math.random() - 0.5) * 2 * currentIntensity;
            offsetY = (Math.random() - 0.5) * 2 * currentIntensity;
        }
        
        public boolean isFinished() {
            return elapsed >= duration;
        }
        
        public double getOffsetX() { return offsetX; }
        public double getOffsetY() { return offsetY; }
    }
}
