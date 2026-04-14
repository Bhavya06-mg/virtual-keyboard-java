import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;
import org.opencv.videoio.VideoCapture;
import org.opencv.highgui.HighGui;

import java.util.List;

/**
 * VirtualKeyboardApp — Main application loop.
 *
 * GESTURES:
 *   LEFT  hand move        -> OS mouse moves
 *   LEFT  hand pinch       -> Click / drag
 *   LEFT  hand FIST        -> QUIT the app
 *   RIGHT hand hover       -> Highlights keyboard key
 *   RIGHT hand pinch       -> Types the key OS-wide
 */
public class VirtualKeyboardApp {

    private static final int    CAM_W          = 1280;
    private static final int    CAM_H          = 720;
    private static final double SMOOTHING      = 5.0;
    private static final double PINCH_DIST     = 40.0;
    private static final int    CLICK_COOLDOWN = 20;
    private static final int    FIST_FRAMES    = 5;
    private static final int    KB_START_X     = 640;
    private static final int    KB_START_Y     = 180;

    private final VideoCapture       capture;
    private final HandTracker        handTracker;
    private final KeyboardLayout     keyboard;
    private final MouseController    mouse;
    private final KeyboardController keys;

    private boolean keyTyped       = false;
    private int     cooldownCount  = 0;
    private int     fistFrameCount = 0;

    private static final Scalar CLR_LEFT_HAND    = new Scalar(0,   200, 255);
    private static final Scalar CLR_RIGHT_HAND   = new Scalar(255, 200, 0);
    private static final Scalar CLR_PINCH_ACTIVE = new Scalar(0,   255, 0);
    private static final Scalar CLR_FIST         = new Scalar(0,   0,   255);
    private static final Scalar CLR_WHITE        = new Scalar(255, 255, 255);

    public VirtualKeyboardApp(VideoCapture capture) {
        this.capture     = capture;
        this.handTracker = new HandTracker();
        this.keyboard    = new KeyboardLayout(KB_START_X, KB_START_Y);
        this.mouse       = new MouseController(CAM_W, CAM_H, SMOOTHING);
        this.keys        = new KeyboardController();
    }

    public void run() {
        Mat frame = new Mat();
        String windowName = "Virtual Keyboard - Java Edition";

        HighGui.namedWindow(windowName, HighGui.WINDOW_NORMAL);
        HighGui.resizeWindow(windowName, 1600, 900);

        System.out.println("[App] Running! Make a FIST with LEFT hand to quit.");

        boolean shouldQuit = false;

        while (!shouldQuit) {
            if (!capture.read(frame) || frame.empty()) break;

            Core.flip(frame, frame, 1);

            List<HandTracker.HandResult> hands = handTracker.detect(frame);

            Button hoveredBtn = null;
            Button clickedBtn = null;

            for (HandTracker.HandResult hand : hands) {
                int fw = frame.cols(), fh = frame.rows();

                int[] indexTip = hand.getIndexTip(fw, fh);
                int[] thumbTip = hand.getThumbTip(fw, fh);
                int ix = indexTip[0], iy = indexTip[1];
                int tx = thumbTip[0], ty = thumbTip[1];

                double  dist    = Math.hypot(ix - tx, iy - ty);
                boolean isPinch = dist < PINCH_DIST;
                boolean isFist  = detectFist(hand, fw, fh);

                if (hand.label.equals("Left")) {

                    // FIST = QUIT
                    if (isFist) {
                        fistFrameCount++;
                        drawFistWarning(frame, fistFrameCount);
                        if (fistFrameCount >= FIST_FRAMES) {
                            System.out.println("[App] FIST held! Closing...");
                            shouldQuit = true;
                            break;
                        }
                    } else {
                        fistFrameCount = 0;
                    }

                    // Mouse control
                    mouse.moveMouse(ix, iy);
                    if (isPinch) mouse.startDrag();
                    else         mouse.stopDrag();

                    Scalar dotColor = isFist  ? CLR_FIST :
                                      isPinch ? CLR_PINCH_ACTIVE : CLR_LEFT_HAND;

                    Imgproc.circle(frame, new Point(ix, iy), 10, dotColor, Core.FILLED);
                    Imgproc.circle(frame, new Point(tx, ty), 10, dotColor, Core.FILLED);
                    Imgproc.line(frame, new Point(ix, iy), new Point(tx, ty), dotColor, 4);

                    String status = isFist  ? "FIST - QUIT [" + fistFrameCount + "/" + FIST_FRAMES + "]"
                                  : isPinch ? "DRAG" : "MOUSE";
                    Imgproc.putText(frame, status, new Point(ix + 12, iy - 8),
                        Imgproc.FONT_HERSHEY_PLAIN, 1.4, dotColor, 2);

                } else {
                    // RIGHT HAND: Keyboard
                    hoveredBtn = keyboard.getButtonAt(ix, iy);

                    if (hoveredBtn != null && isPinch && !keyTyped) {
                        clickedBtn    = hoveredBtn;
                        keys.type(hoveredBtn.label);
                        keyTyped      = true;
                        cooldownCount = 0;
                    }

                    Scalar dotColor = isPinch ? CLR_PINCH_ACTIVE : CLR_RIGHT_HAND;
                    Imgproc.circle(frame, new Point(ix, iy), 8, dotColor, Core.FILLED);
                    Imgproc.circle(frame, new Point(tx, ty), 8, dotColor, Core.FILLED);
                    Imgproc.line(frame, new Point(ix, iy), new Point(tx, ty), dotColor, 3);
                    Imgproc.putText(frame, "KEYBOARD" + (isPinch ? " [PINCH]" : ""),
                        new Point(ix + 12, iy - 8),
                        Imgproc.FONT_HERSHEY_PLAIN, 1.4, CLR_RIGHT_HAND, 2);

                    handTracker.drawLandmarks(frame, hand);
                }
            }

            if (keyTyped && ++cooldownCount > CLICK_COOLDOWN) keyTyped = false;

            keyboard.draw(frame, hoveredBtn, clickedBtn);
            drawHUD(frame, hands.size());
            HighGui.imshow(windowName, frame);

            int key = HighGui.waitKey(1);
            if (key == 'q' || key == 'Q' || key == 27) break;
        }

        frame.release();
    }

    // Fist = both index tip and thumb tip are close to wrist
    private boolean detectFist(HandTracker.HandResult hand, int fw, int fh) {
        int[] index = hand.getIndexTip(fw, fh);
        int[] wrist = hand.getLandmarkPx(0, fw, fh);
        int[] thumb = hand.getThumbTip(fw, fh);

        double normIndex = Math.hypot(index[0]-wrist[0], index[1]-wrist[1]) / fh;
        double normThumb = Math.hypot(thumb[0]-wrist[0], thumb[1]-wrist[1]) / fh;

        return normIndex < 0.18 && normThumb < 0.18;
    }

    // Red countdown bar when fist is held
    private void drawFistWarning(Mat frame, int count) {
        int progress = (int)((double) count / FIST_FRAMES * 100);
        String msg = "FIST! Hold to QUIT... " + progress + "%";

        Imgproc.putText(frame, msg,
            new Point(frame.cols()/2 - 200, frame.rows() - 30),
            Imgproc.FONT_HERSHEY_PLAIN, 2.0, new Scalar(0,0,0), 4);
        Imgproc.putText(frame, msg,
            new Point(frame.cols()/2 - 202, frame.rows() - 32),
            Imgproc.FONT_HERSHEY_PLAIN, 2.0, CLR_FIST, 2);

        // Progress bar
        int barW = (int)((double) count / FIST_FRAMES * 400);
        int barX = frame.cols()/2 - 200;
        int barY = frame.rows() - 60;
        Imgproc.rectangle(frame, new Point(barX, barY), new Point(barX+400, barY+15), CLR_WHITE, 1);
        Imgproc.rectangle(frame, new Point(barX, barY), new Point(barX+barW, barY+15), CLR_FIST, Core.FILLED);
    }

    private void drawHUD(Mat frame, int handCount) {
        int y = 30;
        String[] lines = {
            "Virtual Keyboard  |  Java + OpenCV",
            "Hands detected: " + handCount,
            "LEFT  hand -> Mouse | Pinch = Click",
            "RIGHT hand -> Keyboard | Pinch = Type",
            "LEFT FIST (hold) -> QUIT APP"
        };
        for (String line : lines) {
            Imgproc.putText(frame, line, new Point(11, y+1),
                Imgproc.FONT_HERSHEY_PLAIN, 1.3, new Scalar(0,0,0), 2);
            Imgproc.putText(frame, line, new Point(10, y),
                Imgproc.FONT_HERSHEY_PLAIN, 1.3, new Scalar(220,220,220), 1);
            y += 24;
        }
    }
}