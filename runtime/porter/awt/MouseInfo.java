package porter.awt;

import org.teavm.interop.Import;

public class MouseInfo {
    @Import(module = "input", name = "screenX")
    static native int screenX();

    @Import(module = "input", name = "screenY")
    static native int screenY();

    public static PointerInfo getPointerInfo() {
        return new PointerInfo();
    }
}
