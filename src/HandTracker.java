import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;

import java.util.ArrayList;
import java.util.List;

public class HandTracker {

    public static class HandResult {
        public float[] landmarks;
        public String  label;
        public boolean valid;

        public HandResult(float[] landmarks, String label) {
            this.landmarks = landmarks;
            this.label     = label;
            this.valid     = true;
        }

        public int[] getLandmarkPx(int idx, int frameW, int frameH) {
            int x = (int)(landmarks[idx * 2]     * frameW);
            int y = (int)(landmarks[idx * 2 + 1] * frameH);
            return new int[]{x, y};
        }

        public int[] getThumbTip(int frameW, int frameH)  { return getLandmarkPx(4, frameW, frameH); }
        public int[] getIndexTip(int frameW, int frameH)  { return getLandmarkPx(8, frameW, frameH); }
    }

    private final int SMOOTH_FRAMES = 5;
    private List<int[]> indexHistory0 = new ArrayList<>();
    private List<int[]> indexHistory1 = new ArrayList<>();
    private List<int[]> thumbHistory0 = new ArrayList<>();
    private List<int[]> thumbHistory1 = new ArrayList<>();

    public HandTracker() {
        System.out.println("[HandTracker] Improved skin-color detection ready!");
    }

    public List<HandResult> detect(Mat bgrFrame) {
        List<HandResult> results = new ArrayList<>();
        int frameW = bgrFrame.cols();
        int frameH = bgrFrame.rows();

        // Dual skin detection: HSV + YCrCb combined
        Mat hsv   = new Mat();
        Mat ycrcb = new Mat();
        Imgproc.cvtColor(bgrFrame, hsv,   Imgproc.COLOR_BGR2HSV);
        Imgproc.cvtColor(bgrFrame, ycrcb, Imgproc.COLOR_BGR2YCrCb);

        Mat maskHSV   = new Mat();
        Mat maskYCrCb = new Mat();
        Core.inRange(hsv,   new Scalar(0, 15, 80),    new Scalar(25, 220, 255),  maskHSV);
        Core.inRange(ycrcb, new Scalar(0, 133, 77),   new Scalar(255, 173, 127), maskYCrCb);

        Mat mask = new Mat();
        Core.bitwise_or(maskHSV, maskYCrCb, mask);

        // Morphological cleanup to remove noise
        Mat kernel = Imgproc.getStructuringElement(Imgproc.MORPH_ELLIPSE, new Size(5, 5));
        Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_OPEN,  kernel);
        Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_CLOSE, kernel);
        Imgproc.GaussianBlur(mask, mask, new Size(5, 5), 0);
        Imgproc.threshold(mask, mask, 127, 255, Imgproc.THRESH_BINARY);

        // Find contours
        List<MatOfPoint> contours = new ArrayList<>();
        Imgproc.findContours(mask, contours, new Mat(),
            Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE);

        contours.sort((a, b) -> Double.compare(
            Imgproc.contourArea(b), Imgproc.contourArea(a)));

        int handCount = 0;
        for (int i = 0; i < Math.min(3, contours.size()); i++) {
            double area = Imgproc.contourArea(contours.get(i));
            if (area < 4000 || handCount >= 2) continue;

            Rect bbox = Imgproc.boundingRect(contours.get(i));
            double aspect = (double) bbox.width / bbox.height;
            if (aspect > 2.5) continue;

            Point[] pts = contours.get(i).toArray();

            // Find key extreme points
            Point topPoint   = pts[0];
            Point leftPoint  = pts[0];
            Point rightPoint = pts[0];
            for (Point p : pts) {
                if (p.y < topPoint.y)  topPoint  = p;
                if (p.x < leftPoint.x) leftPoint  = p;
                if (p.x > rightPoint.x) rightPoint = p;
            }

            float cx     = (bbox.x + bbox.width  * 0.5f) / frameW;
            float indexX = (float) topPoint.x / frameW;
            float indexY = (float) topPoint.y / frameH;

            // Determine left/right hand label
            String label = (bbox.x + bbox.width / 2 > frameW / 2) ? "Left" : "Right";
            if (handCount == 1 && !results.isEmpty()) {
                label = results.get(0).label.equals("Left") ? "Right" : "Left";
            }

            // Thumb side based on hand label
            float thumbX = label.equals("Right")
                ? (float) leftPoint.x / frameW
                : (float) rightPoint.x / frameW;
            float thumbY = (float)(bbox.y + bbox.height * 0.1) / frameH;

            // Build landmark array
            float[] lm = new float[42];
            lm[0]  = cx;
            lm[1]  = (bbox.y + bbox.height * 0.95f) / frameH; // wrist
            lm[8]  = thumbX; lm[9]  = thumbY;                 // thumb tip
            lm[16] = indexX; lm[17] = indexY;                 // index tip

            float[] smoothed = applySmoothing(handCount, lm, frameW, frameH,
                (int)(indexX * frameW), (int)(indexY * frameH),
                (int)(thumbX * frameW), (int)(thumbY * frameH));

            results.add(new HandResult(smoothed, label));
            handCount++;
        }

        // Release memory
        hsv.release(); ycrcb.release();
        maskHSV.release(); maskYCrCb.release();
        mask.release(); kernel.release();

        return results;
    }

    private float[] applySmoothing(int handIdx, float[] lm, int frameW, int frameH,
            int rawIX, int rawIY, int rawTX, int rawTY) {

        List<int[]> iHist = (handIdx == 0) ? indexHistory0 : indexHistory1;
        List<int[]> tHist = (handIdx == 0) ? thumbHistory0 : thumbHistory1;

        iHist.add(new int[]{rawIX, rawIY});
        tHist.add(new int[]{rawTX, rawTY});
        if (iHist.size() > SMOOTH_FRAMES) iHist.remove(0);
        if (tHist.size() > SMOOTH_FRAMES) tHist.remove(0);

        int aIX=0,aIY=0,aTX=0,aTY=0;
        for (int[] p : iHist) { aIX+=p[0]; aIY+=p[1]; }
        for (int[] p : tHist) { aTX+=p[0]; aTY+=p[1]; }
        aIX/=iHist.size(); aIY/=iHist.size();
        aTX/=tHist.size(); aTY/=tHist.size();

        float[] s = lm.clone();
        s[16]=(float)aIX/frameW; s[17]=(float)aIY/frameH;
        s[8] =(float)aTX/frameW; s[9] =(float)aTY/frameH;
        return s;
    }

    public void drawLandmarks(Mat frame, HandResult hand) {
        int w = frame.cols(), h = frame.rows();
        Scalar color = hand.label.equals("Left")
            ? new Scalar(0, 200, 255) : new Scalar(255, 200, 0);

        int[] index = hand.getIndexTip(w, h);
        int[] thumb = hand.getThumbTip(w, h);
        int[] wrist = hand.getLandmarkPx(0, w, h);

        Imgproc.circle(frame, new Point(index[0], index[1]), 8, color, Core.FILLED);
        Imgproc.circle(frame, new Point(thumb[0], thumb[1]), 8, color, Core.FILLED);
        Imgproc.circle(frame, new Point(wrist[0], wrist[1]), 5, color, 2);
        Imgproc.line(frame, new Point(index[0], index[1]),
            new Point(thumb[0], thumb[1]), color, 2);
    }
}