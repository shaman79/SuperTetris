package com.supertetris.objects;

import com.supertetris.config.GameConfig;
import java.awt.Color;

/**
 * Represents the different Tetromino types.
 */
public enum TetrominoType {
    I(GameConfig.COLOR_I, new int[][][] {
        // Rotation 0
        {{0,0}, {1,0}, {2,0}, {3,0}},
        // Rotation 90
        {{2,0}, {2,1}, {2,2}, {2,3}},
        // Rotation 180
        {{0,2}, {1,2}, {2,2}, {3,2}},
        // Rotation 270
        {{1,0}, {1,1}, {1,2}, {1,3}}
    }, 4),
    
    O(GameConfig.COLOR_O, new int[][][] {
        // O piece doesn't rotate
        {{0,0}, {1,0}, {0,1}, {1,1}},
        {{0,0}, {1,0}, {0,1}, {1,1}},
        {{0,0}, {1,0}, {0,1}, {1,1}},
        {{0,0}, {1,0}, {0,1}, {1,1}}
    }, 2),
    
    T(GameConfig.COLOR_T, new int[][][] {
        {{1,0}, {0,1}, {1,1}, {2,1}},
        {{1,0}, {1,1}, {2,1}, {1,2}},
        {{0,1}, {1,1}, {2,1}, {1,2}},
        {{1,0}, {0,1}, {1,1}, {1,2}}
    }, 3),
    
    S(GameConfig.COLOR_S, new int[][][] {
        {{1,0}, {2,0}, {0,1}, {1,1}},
        {{1,0}, {1,1}, {2,1}, {2,2}},
        {{1,1}, {2,1}, {0,2}, {1,2}},
        {{0,0}, {0,1}, {1,1}, {1,2}}
    }, 3),
    
    Z(GameConfig.COLOR_Z, new int[][][] {
        {{0,0}, {1,0}, {1,1}, {2,1}},
        {{2,0}, {1,1}, {2,1}, {1,2}},
        {{0,1}, {1,1}, {1,2}, {2,2}},
        {{1,0}, {0,1}, {1,1}, {0,2}}
    }, 3),
    
    J(GameConfig.COLOR_J, new int[][][] {
        {{0,0}, {0,1}, {1,1}, {2,1}},
        {{1,0}, {2,0}, {1,1}, {1,2}},
        {{0,1}, {1,1}, {2,1}, {2,2}},
        {{1,0}, {1,1}, {0,2}, {1,2}}
    }, 3),
    
    L(GameConfig.COLOR_L, new int[][][] {
        {{2,0}, {0,1}, {1,1}, {2,1}},
        {{1,0}, {1,1}, {1,2}, {2,2}},
        {{0,1}, {1,1}, {2,1}, {0,2}},
        {{0,0}, {1,0}, {1,1}, {1,2}}
    }, 3);
    
    private final Color color;
    private final int[][][] rotations; // [rotation][block][x,y]
    private final int size; // bounding box size
    
    TetrominoType(Color color, int[][][] rotations, int size) {
        this.color = color;
        this.rotations = rotations;
        this.size = size;
    }
    
    public Color getColor() {
        return color;
    }
    
    public int[][] getBlocks(int rotation) {
        return rotations[rotation % 4];
    }
    
    public int getSize() {
        return size;
    }
    
    public static TetrominoType random() {
        TetrominoType[] types = values();
        return types[(int)(Math.random() * types.length)];
    }
}
