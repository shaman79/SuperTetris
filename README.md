# Super Tetris Battle

A competitive two-player Tetris game designed for multitouch displays using the TUIO protocol.

## Features

- **Two-player competitive Tetris** - Players compete side-by-side
- **Touch controls** - Tap to rotate, swipe to move, swipe down to hard drop
- **Keyboard support** - For testing without touch hardware
- **Attack system** - Clear lines to send garbage to your opponent
- **Multiple rounds** - Best of 3 rounds wins the game
- **Visual effects** - Screen shake, smooth animations

## Controls

### Touch Controls
- **Tap** - Rotate piece clockwise
- **Swipe Left/Right** - Move piece
- **Swipe Down** - Hard drop

### Keyboard Controls (for testing)

**Player 1 (Left Side):**
- `A` / `D` - Move left/right
- `S` - Soft drop
- `W` - Hard drop
- `Q` / `E` - Rotate counter-clockwise/clockwise
- `Shift` - Hold piece

**Player 2 (Right Side):**
- `←` / `→` - Move left/right
- `↓` - Soft drop
- `↑` - Hard drop
- `.` / `/` - Rotate counter-clockwise/clockwise
- `Ctrl` - Hold piece

### General
- `ESC` - Quit
- `F1` - Toggle debug info

## Building

Requires Java 17+ and Maven.

```bash
# Build the game
build.cmd

# Run the game
run.cmd [--windowed] [--debug] [--tuio-port=PORT]
```

### Command Line Options
- `--windowed` or `-w` - Run in windowed mode (default: fullscreen)
- `--debug` or `-d` - Show debug information
- `--tuio-port=PORT` - Set TUIO port (default: 3333)

## Scoring

| Clear Type | Points | Garbage Sent |
|------------|--------|--------------|
| Single     | 100    | 0            |
| Double     | 300    | 1            |
| Triple     | 500    | 2            |
| Tetris     | 800    | 4            |

Points are multiplied by the current level. Combo bonuses and back-to-back Tetris bonuses also apply.

## Project Structure

```
src/main/java/com/supertetris/
├── SuperTetrisGame.java     # Main entry point
├── config/
│   └── GameConfig.java      # Game configuration
├── engine/
│   └── TetrisEngine.java    # Game logic
├── objects/
│   ├── Tetromino.java       # Tetromino piece
│   ├── TetrominoType.java   # Piece types (I, O, T, S, Z, J, L)
│   ├── TetrisBoard.java     # Game board
│   └── Player.java          # Player state
├── render/
│   └── TetrisRenderer.java  # Graphics rendering
├── input/
│   ├── TouchListener.java   # Touch interface
│   ├── TouchPoint.java      # Touch data
│   ├── TouchManager.java    # TUIO input
│   └── InputSimulator.java  # Mouse/keyboard input
└── effects/
    └── EffectManager.java   # Visual effects
```

## TUIO Setup

For use with a TUIO-compatible multitouch display:

1. Install TUIO server software (e.g., reacTIVision, TUIOPad)
2. Configure the server to send on port 3333 (or use `--tuio-port` option)
3. Run the game in fullscreen mode

## Credits

Based on the SuperNinja game architecture by shaman79.
