package org.lwjgl.input;

import org.teavm.interop.Import;

public class Keyboard {
    private static final String[] NAMES =
            ("NONE ESCAPE 1 2 3 4 5 6 7 8 9 0 MINUS EQUALS BACK TAB Q W E R T Y U I O P LBRACKET RBRACKET RETURN LCONTROL "
                            + "A S D F G H J K L SEMICOLON APOSTROPHE GRAVE LSHIFT BACKSLASH Z X C V B N M COMMA PERIOD SLASH RSHIFT MULTIPLY LMENU SPACE CAPITAL "
                            + "F1 F2 F3 F4 F5 F6 F7 F8 F9 F10 NUMLOCK SCROLL NUMPAD7 NUMPAD8 NUMPAD9 SUBTRACT NUMPAD4 NUMPAD5 NUMPAD6 ADD NUMPAD1 NUMPAD2 NUMPAD3 NUMPAD0 DECIMAL")
                    .split(" ");

    public static void create() {}

    public static void destroy() {}

    public static void poll() {}

    public static boolean isRepeatEvent() {
        return false;
    }

    public static boolean isCreated() {
        return true;
    }

    public static String getKeyName(int k) {
        if (k >= 0 && k < NAMES.length) return NAMES[k];
        switch (k) {
            case 87:
                return "F11";
            case 88:
                return "F12";
            case 156:
                return "NUMPADENTER";
            case 157:
                return "RCONTROL";
            case 181:
                return "DIVIDE";
            case 184:
                return "RMENU";
            case 197:
                return "PAUSE";
            case 199:
                return "HOME";
            case 200:
                return "UP";
            case 201:
                return "PRIOR";
            case 203:
                return "LEFT";
            case 205:
                return "RIGHT";
            case 207:
                return "END";
            case 208:
                return "DOWN";
            case 209:
                return "NEXT";
            case 210:
                return "INSERT";
            case 211:
                return "DELETE";
            default:
                return null;
        }
    }

    @Import(module = "input", name = "repeat")
    public static native void enableRepeatEvents(boolean b);

    @Import(module = "input", name = "keyNext")
    public static native boolean next();

    @Import(module = "input", name = "key")
    public static native int getEventKey();

    @Import(module = "input", name = "keyDown")
    public static native boolean getEventKeyState();

    @Import(module = "input", name = "keyChar")
    private static native int ch();

    @Import(module = "input", name = "isKey")
    public static native boolean isKeyDown(int k);

    public static char getEventCharacter() {
        return (char) ch();
    }
}
