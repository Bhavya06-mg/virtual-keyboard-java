import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;

/**
 * Represents a single key button on the virtual keyboard.
 * Handles its own rendering (normal, hovered, clicked states).
 */
public class Button {

    public int x, y;          // Top-left corner
    public int width, height;  // Button dimensions
    public String label;       // Key label (e.g. "A", "Space")

    // Rendering colors (BGR format for OpenCV)
    private static final Scalar COLOR_BORDER_NORMAL  = new Scalar(255, 255, 255); // White
    private static final Scalar COLOR_BORDER_HOVER   = new Scalar(255, 255, 255);
    private static final Scalar COLOR_FILL_CLICK     = new Scalar(0,   255, 0);   // Green
    private static final Scalar COLOR_FILL_HOVER     = new Scalar(255, 255, 255);
    private static final Scalar COLOR_TEXT           = new Scalar(255, 255, 255);
    private static final Scalar COLOR_TEXT_SHADOW    = new Scalar(100, 100, 100);

    public Button(int x, int y, String label, int width, int height) {
        this.x      = x;
        this.y      = y;
        this.label  = label;
        this.width  = width;
        this.height = height;
    }

    /** Returns true if the given point (px, py) is inside this button */
    public boolean contains(int px, int py) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }

    /**
     * Draws this button onto the provided image.
     *
     * @param img       The frame to draw on
     * @param isHovered Whether the finger is currently over this button
     * @param isClicked Whether a pinch/click is happening on this button
     */
    public void draw(Mat img, boolean isHovered, boolean isClicked) {
        int imgH = img.rows();
        int imgW = img.cols();

        // Bounds check
        if (x < 0 || y < 0 || x + width > imgW || y + height > imgH) return;

        // --- Glassmorphism fill overlay ---
        if (isClicked || isHovered) {
            Mat roi = img.submat(new Rect(x, y, width, height));
            Mat colorRect = new Mat(height, width, img.type());

            Scalar fillColor = isClicked ? COLOR_FILL_CLICK : COLOR_FILL_HOVER;
            colorRect.setTo(fillColor);

            double alpha = isClicked ? 0.45 : 0.20;
            Core.addWeighted(roi, 1.0 - alpha, colorRect, alpha, 0, roi);

            colorRect.release();
        }

        // --- Border ---
        int borderThickness = isHovered ? 2 : 1;
        Imgproc.rectangle(img,
            new Point(x, y),
            new Point(x + width, y + height),
            COLOR_BORDER_NORMAL,
            borderThickness);

        // --- Text ---
        int fontFace    = Imgproc.FONT_HERSHEY_PLAIN;
        double fontScale = (label.equals("Space")) ? 1.4 : 2.0;
        int thickness   = 2;

        Size textSize = Imgproc.getTextSize(label, fontFace, fontScale, thickness, null);
        int textX = x + (int)((width  - textSize.width)  / 2);
        int textY = y + (int)((height + textSize.height) / 2) - 2;

        // Shadow
        Imgproc.putText(img, label,
            new Point(textX + 2, textY + 2),
            fontFace, fontScale, COLOR_TEXT_SHADOW, thickness);

        // Main text
        Imgproc.putText(img, label,
            new Point(textX, textY),
            fontFace, fontScale, COLOR_TEXT, thickness);
    }
}