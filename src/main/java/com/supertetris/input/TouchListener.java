package com.supertetris.input;

/**
 * Interface for receiving touch events.
 */
public interface TouchListener {
    void onTouchDown(TouchPoint touch);
    void onTouchMove(TouchPoint touch);
    void onTouchUp(TouchPoint touch);
    void onTouchFrame(java.util.List<TouchPoint> activeTouches);
}
