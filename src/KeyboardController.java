import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;

/**
 * KeyboardController — wraps java.awt.Robot to type keys at the OS level.
 *
 * This is the Java equivalent of Python's pynput.keyboard.Controller.
 * It uses Robot.keyPress/keyRelease which works system-wide — so the
 * virtual keyboard types into ANY focused application (browser, notepad, etc.)
 */
public class KeyboardController {

    private final Robot robot;

    // Maps button label strings → Java KeyEvent VK codes
    private static final Map<String, Integer> KEY_MAP = new HashMap<>();

    static {
        // Letters A-Z
        for (char c = 'A'; c <= 'Z'; c++) {
            KEY_MAP.put(String.valueOf(c), (int) c);
        }

        // Digits 0-9
        for (char c = '0'; c <= '9'; c++) {
            KEY_MAP.put(String.valueOf(c), (int) c);
        }

        // Punctuation and special
        KEY_MAP.put("Space", KeyEvent.VK_SPACE);
        KEY_MAP.put(" ",     KeyEvent.VK_SPACE);
        KEY_MAP.put(",",     KeyEvent.VK_COMMA);
        KEY_MAP.put(".",     KeyEvent.VK_PERIOD);
        KEY_MAP.put("/",     KeyEvent.VK_SLASH);
        KEY_MAP.put(";",     KeyEvent.VK_SEMICOLON);
        KEY_MAP.put("'",     KeyEvent.VK_QUOTE);
        KEY_MAP.put("[",     KeyEvent.VK_OPEN_BRACKET);
        KEY_MAP.put("]",     KeyEvent.VK_CLOSE_BRACKET);
        KEY_MAP.put("\\",    KeyEvent.VK_BACK_SLASH);
        KEY_MAP.put("-",     KeyEvent.VK_MINUS);
        KEY_MAP.put("=",     KeyEvent.VK_EQUALS);
        KEY_MAP.put("`",     KeyEvent.VK_BACK_QUOTE);
        KEY_MAP.put("BS",    KeyEvent.VK_BACK_SPACE);
        KEY_MAP.put("DEL",   KeyEvent.VK_DELETE);
        KEY_MAP.put("Enter", KeyEvent.VK_ENTER);
        KEY_MAP.put("Tab",   KeyEvent.VK_TAB);
        KEY_MAP.put("Esc",   KeyEvent.VK_ESCAPE);
        KEY_MAP.put("Caps",  KeyEvent.VK_CAPS_LOCK);
        KEY_MAP.put("Shift", KeyEvent.VK_SHIFT);
        KEY_MAP.put("Ctrl",  KeyEvent.VK_CONTROL);
        KEY_MAP.put("Alt",   KeyEvent.VK_ALT);
        KEY_MAP.put("LEFT",  KeyEvent.VK_LEFT);
        KEY_MAP.put("RIGHT", KeyEvent.VK_RIGHT);
        KEY_MAP.put("UP",    KeyEvent.VK_UP);
        KEY_MAP.put("DOWN",  KeyEvent.VK_DOWN);
    }

    public KeyboardController() {
        Robot r = null;
        try {
            r = new Robot();
            r.setAutoDelay(0);
            r.setAutoWaitForIdle(false);
        } catch (AWTException e) {
            System.err.println("[KeyboardController] Failed to init Robot: " + e.getMessage());
        }
        this.robot = r;
        System.out.println("[KeyboardController] Ready. Types at OS level into any focused window.");
    }

    /**
     * Press and release a key identified by its label string.
     * E.g. type("A"), type("Space"), type(",")
     */
    public void type(String label) {
        if (robot == null) return;

        Integer keyCode = KEY_MAP.get(label.toUpperCase());
        if (keyCode == null) {
            keyCode = KEY_MAP.get(label); // try original case (for Space, Enter, etc.)
        }

        if (keyCode != null) {
            try {
                robot.keyPress(keyCode);
                robot.delay(30);
                robot.keyRelease(keyCode);
                System.out.println("[Typed] " + label);
            } catch (IllegalArgumentException e) {
                System.err.println("[KeyboardController] Invalid key code for: " + label);
            }
        } else {
            System.err.println("[KeyboardController] Unknown key label: " + label);
        }
    }

    /**
     * Type a whole string (useful for testing)
     */
    public void typeString(String text) {
        for (char c : text.toCharArray()) {
            type(String.valueOf(c).toUpperCase());
            try { Thread.sleep(40); } catch (InterruptedException ignored) {}
        }
    }
}