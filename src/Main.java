import org.opencv.core.*;
import org.opencv.videoio.VideoCapture;
import org.opencv.highgui.HighGui;

/**
 * Virtual Keyboard & Air Mouse System - Java Edition
 *
 * Dependencies:
 *   - OpenCV 4.x Java bindings (opencv-4xx.jar + native lib)
 *   - MediaPipe Hand Landmarker ONNX model (or use DNN module)
 *
 * Controls:
 *   LEFT  hand → OS Mouse (move + pinch to click/drag)
 *   RIGHT hand → Virtual Keyboard (hover + pinch to type)
 *
 * Run:
 *   javac -cp ".;opencv-490.jar" src/*.java -d out/
 *   java  -cp ".;opencv-490.jar;out" -Djava.library.path=. Main
 */
public class Main {

    static {
        // Load OpenCV native library
        // On Windows: System.load("C:/opencv/build/java/x64/opencv_java490.dll");
        // On Linux:   System.load("/usr/local/lib/libopencv_java490.so");
        // On Mac:     System.load("/usr/local/lib/libopencv_java490.dylib");
        System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
    }

    public static void main(String[] args) {
        System.out.println("==============================================");
        System.out.println("  Virtual Keyboard & Air Mouse - Java Edition");
        System.out.println("==============================================");
        System.out.println("Controls:");
        System.out.println("  LEFT  hand  -> Move OS mouse | Pinch = Click/Drag");
        System.out.println("  RIGHT hand  -> Hover over keys | Pinch = Type");
        System.out.println("Press 'Q' in the window to quit.");
        System.out.println();

        VideoCapture cap = new VideoCapture(0); // Try index 1 if 0 doesn't work
        if (!cap.isOpened()) {
            System.err.println("[ERROR] Cannot open webcam. Try changing index in new VideoCapture(0)");
            return;
        }

        cap.set(3, 1280); // Width
        cap.set(4, 720);  // Height

        VirtualKeyboardApp app = new VirtualKeyboardApp(cap);
        app.run();

        cap.release();
        HighGui.destroyAllWindows();
        System.out.println("Goodbye!");
    }
}