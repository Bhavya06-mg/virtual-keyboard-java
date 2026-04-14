import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages the full virtual keyboard layout:
 *   - 3 rows of letter keys (QWERTY layout)
 *   - Spacebar
 *   - Glassmorphism background panel
 *   - Hit-test and rendering
 */
public class KeyboardLayout {

    public  List<Button> buttons = new ArrayList<>();

    // Keyboard panel geometry
    private final int kbX, kbY, kbW, kbH;

    // Key grid config
    private static final int KEY_W     = 50;
    private static final int KEY_H     = 50;
    private static final int KEY_GAP   = 10; // space between keys → step = 60
    private static final int KEY_STEP  = KEY_W + KEY_GAP;

    private static final String[][] ROWS = {
        {"Q","W","E","R","T","Y","U","I","O","P"},
        {"A","S","D","F","G","H","J","K","L",";"},
        {"Z","X","C","V","B","N","M",",",".","/"  }
    };

    public KeyboardLayout(int startX, int startY) {
        // Build letter keys
        for (int row = 0; row < ROWS.length; row++) {
            for (int col = 0; col < ROWS[row].length; col++) {
                int bx = startX + col * KEY_STEP;
                int by = startY + row * KEY_STEP;
                buttons.add(new Button(bx, by, ROWS[row][col], KEY_W, KEY_H));
            }
        }

        // Spacebar: 6 keys wide, positioned at row 3
        int spaceW = KEY_STEP * 6 - KEY_GAP;
        int spaceX = startX + 2 * KEY_STEP;
        int spaceY = startY + 3 * KEY_STEP;
        buttons.add(new Button(spaceX, spaceY, "Space", spaceW, KEY_H));

        // Keyboard background panel
        kbX = startX - 20;
        kbY = startY - 20;
        kbW = KEY_STEP * 10 - KEY_GAP + 40;
        kbH = KEY_STEP * 4 - KEY_GAP + 40;
    }

    /**
     * Find which button (if any) contains the given point.
     * Returns null if none.
     */
    public Button getButtonAt(int px, int py) {
        for (Button btn : buttons) {
            if (btn.contains(px, py)) return btn;
        }
        return null;
    }

    /**
     * Draw the glassmorphism background panel + all keys.
     *
     * @param img         Frame to draw on
     * @param hoveredBtn  The button currently hovered (or null)
     * @param clickedBtn  The button currently being clicked (or null)
     */
    public void draw(Mat img, Button hoveredBtn, Button clickedBtn) {
        drawBackground(img);
        for (Button btn : buttons) {
            boolean hovered = (btn == hoveredBtn);
            boolean clicked = (btn == clickedBtn);
            btn.draw(img, hovered, clicked);
        }
    }

    /** Renders a blurred frosted-glass panel behind the keyboard */
    private void drawBackground(Mat img) {
        int imgH = img.rows();
        int imgW = img.cols();

        // Bounds check
        if (kbX < 0 || kbY < 0 || kbX + kbW > imgW || kbY + kbH > imgH) return;

        Rect roi = new Rect(kbX, kbY, kbW, kbH);
        Mat panel = img.submat(roi);

        // Gaussian blur for glass effect
        Imgproc.GaussianBlur(panel, panel, new Size(45, 45), 0);

        // Slight white tint
        Mat tint = new Mat(kbH, kbW, img.type(), new Scalar(255, 255, 255));
        Core.addWeighted(panel, 0.95, tint, 0.05, 0, panel);
        tint.release();

        // White border around panel
        Imgproc.rectangle(img,
            new Point(kbX, kbY),
            new Point(kbX + kbW, kbY + kbH),
            new Scalar(255, 255, 255), 2);
    }
}