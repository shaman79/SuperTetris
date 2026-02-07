package com.supertetris.objects;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a player in the game.
 */
public class Player {
    
    private static final double BOOST_DURATION = 5.0; // Each boost lasts 5 seconds
    private static final double BOOST_AMOUNT = 0.6;   // 30% speed increase per boost
    
    private final int id;
    private final String name;
    private int score;
    private int lines;
    private int level;
    private int roundsWon;
    private int combo;
    private boolean lastClearWasTetris;
    private List<Double> activeBoosts; // List of remaining durations for each boost
    
    public Player(int id, String name) {
        this.id = id;
        this.name = name;
        reset();
    }
    
    public void reset() {
        this.score = 0;
        this.lines = 0;
        this.level = 1;
        this.combo = 0;
        this.lastClearWasTetris = false;
        this.activeBoosts = new ArrayList<>();
    }
    
    public void resetForNewGame() {
        reset();
        this.roundsWon = 0;
    }
    
    public int getId() {
        return id;
    }
    
    public String getName() {
        return name;
    }
    
    public int getScore() {
        return score;
    }
    
    public void addScore(int points) {
        this.score += points;
    }
    
    public int getLines() {
        return lines;
    }
    
    public void addLines(int count) {
        this.lines += count;
    }
    
    public int getLevel() {
        return level;
    }
    
    public void setLevel(int level) {
        this.level = level;
    }
    
    public int getRoundsWon() {
        return roundsWon;
    }
    
    public void winRound() {
        this.roundsWon++;
    }
    
    public int getCombo() {
        return combo;
    }
    
    public void incrementCombo() {
        this.combo++;
    }
    
    public void resetCombo() {
        this.combo = 0;
    }
    
    public boolean wasLastClearTetris() {
        return lastClearWasTetris;
    }
    
    public void setLastClearWasTetris(boolean wasTetris) {
        this.lastClearWasTetris = wasTetris;
    }
    
    public double getSpeedPenalty() {
        // Each active boost adds BOOST_AMOUNT (no cap)
        return activeBoosts.size() * BOOST_AMOUNT;
    }
    
    public void addSpeedBoost() {
        // Add a new boost with full duration
        activeBoosts.add(BOOST_DURATION);
    }
    
    public void updateBoosts(double deltaTime) {
        // Decrease remaining time for all boosts and remove expired ones
        activeBoosts.replaceAll(remaining -> remaining - deltaTime);
        activeBoosts.removeIf(remaining -> remaining <= 0);
    }
    
    public int getActiveBoostCount() {
        return activeBoosts.size();
    }
}
