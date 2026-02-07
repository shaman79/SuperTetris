package com.supertetris.objects;

import java.util.*;

/**
 * Shared piece generator that provides the same piece sequence to both players.
 * Uses the 7-bag randomizer algorithm.
 */
public class SharedPieceGenerator {
    
    private List<TetrominoType> bag;
    private Queue<TetrominoType> upcomingPieces;
    private int pieceIndex;
    private long seed;
    private Random random;
    
    public SharedPieceGenerator() {
        this.seed = System.currentTimeMillis();
        this.random = new Random(seed);
        this.bag = new ArrayList<>();
        this.upcomingPieces = new LinkedList<>();
        this.pieceIndex = 0;
        
        // Pre-fill with enough pieces
        for (int i = 0; i < 14; i++) {
            upcomingPieces.add(generateNext());
        }
    }
    
    public SharedPieceGenerator(long seed) {
        this.seed = seed;
        this.random = new Random(seed);
        this.bag = new ArrayList<>();
        this.upcomingPieces = new LinkedList<>();
        this.pieceIndex = 0;
        
        // Pre-fill with enough pieces
        for (int i = 0; i < 14; i++) {
            upcomingPieces.add(generateNext());
        }
    }
    
    /**
     * Reset with a new seed.
     */
    public void reset() {
        this.seed = System.currentTimeMillis();
        this.random = new Random(seed);
        this.bag.clear();
        this.upcomingPieces.clear();
        this.pieceIndex = 0;
        
        for (int i = 0; i < 14; i++) {
            upcomingPieces.add(generateNext());
        }
    }
    
    /**
     * Reset with a specific seed for reproducibility.
     */
    public void reset(long seed) {
        this.seed = seed;
        this.random = new Random(seed);
        this.bag.clear();
        this.upcomingPieces.clear();
        this.pieceIndex = 0;
        
        for (int i = 0; i < 14; i++) {
            upcomingPieces.add(generateNext());
        }
    }
    
    private void fillBag() {
        bag.addAll(Arrays.asList(TetrominoType.values()));
        // Shuffle using our seeded random
        for (int i = bag.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            TetrominoType temp = bag.get(i);
            bag.set(i, bag.get(j));
            bag.set(j, temp);
        }
    }
    
    private TetrominoType generateNext() {
        if (bag.isEmpty()) {
            fillBag();
        }
        return bag.remove(0);
    }
    
    /**
     * Get the piece at a specific index in the sequence.
     * Both players use the same index to get the same piece.
     */
    public TetrominoType getPieceAt(int index) {
        // Ensure we have enough pieces generated
        while (upcomingPieces.size() <= index) {
            upcomingPieces.add(generateNext());
        }
        
        // Convert queue to list to access by index
        List<TetrominoType> list = new ArrayList<>(upcomingPieces);
        return list.get(index);
    }
    
    /**
     * Get a list of upcoming pieces starting from a given index.
     */
    public List<TetrominoType> getUpcomingPieces(int startIndex, int count) {
        List<TetrominoType> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            result.add(getPieceAt(startIndex + i));
        }
        return result;
    }
    
    public long getSeed() {
        return seed;
    }
}
