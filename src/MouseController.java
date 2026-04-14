import java.awt.*;
import java.awt.event.InputEvent;

/**
 * MouseController — wraps java.awt.Robot to provide:
 *   - Smooth mouse movement (with configurable smoothing factor)
 *   - Left click
 *   - Hold-to-drag (press + release)
 *
 * This is the Java equivalent of Python's pynput.mouse.Controller
 */
public class MouseController {

    private final Robot  robot;
    private final int    screenW;
    private final int    screenH;

    // Smoothing state
    private double smoothX = 0;
    private double smoothY = 0;
    private boolean firstMove = true;

    private boolean isDragging = false;

    /**
     * @param smoothingFactor  Higher = smoother but more lag (5 is a good default)
     */
    private final double smoothingFactor;

    // Dead zone around screen edges (maps camera frame area → screen)
    private static final int FRAME_MARGIN = 100;
    private final int camW;
    private final int camH;

    public MouseController(int camWidth, int camHeight, double smoothingFactor) {
        this.camW = camWidth;
        this.camH = camHeight;
        this.smoothingFactor = smoothingFactor;

        Robot r = null;
        try {
            r = new Robot();
            r.setAutoDelay(0);    // No artificial delay
            r.setAutoWaitForIdle(false);
        } catch (AWTException e) {
            System.err.println("[MouseController] Failed to init Robot: " + e.getMessage());
        }
        this.robot = r;

        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        this.screenW = (int) screen.getWidth();
        this.screenH = (int) screen.getHeight();

        System.out.printf("[MouseController] Screen: %dx%d | Smoothing: %.1f%n",
            screenW, screenH, smoothingFactor);
    }

    /**
     * Map hand index-finger position to screen coordinates and move mouse.
     *
     * @param handX  Index finger X in camera pixel space
     * @param handY  Index finger Y in camera pixel space
     */
    public void moveMouse(int handX, int handY) {
        if (robot == null) return;

        // Map camera zone → full screen (with margin to avoid edge jitter)
        double targetX = mapRange(handX, FRAME_MARGIN, camW - FRAME_MARGIN, 0, screenW);
        double targetY = mapRange(handY, FRAME_MARGIN, camH - FRAME_MARGIN, 0, screenH);

        // Clamp to screen bounds
        targetX = Math.max(0, Math.min(screenW - 1, targetX));
        targetY = Math.max(0, Math.min(screenH - 1, targetY));

        // Exponential smoothing
        if (firstMove) {
            smoothX   = targetX;
            smoothY   = targetY;
            firstMove = false;
        } else {
            smoothX = smoothX + (targetX - smoothX) / smoothingFactor;
            smoothY = smoothY + (targetY - smoothY) / smoothingFactor;
        }

        robot.mouseMove((int) smoothX, (int) smoothY);
    }

    /** Perform a single left click */
    public void leftClick() {
        if (robot == null) return;
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.delay(50);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
    }

    /**
     * Begin holding left mouse button (for drag).
     * Safe to call repeatedly — only presses once.
     */
    public void startDrag() {
        if (robot == null || isDragging) return;
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        isDragging = true;
    }

    /**
     * Release left mouse button (end drag).
     * Safe to call repeatedly.
     */
    public void stopDrag() {
        if (robot == null || !isDragging) return;
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        isDragging = false;
    }

    public boolean isDragging() { return isDragging; }

    /** Reset smooth position tracking (call when hand re-enters frame) */
    public void resetSmoothing() { firstMove = true; }

    // Linear interpolation / range mapping
    private double mapRange(double value, double inMin, double inMax,
                            double outMin, double outMax) {
        return (value - inMin) / (inMax - inMin) * (outMax - outMin) + outMin;
    }
}