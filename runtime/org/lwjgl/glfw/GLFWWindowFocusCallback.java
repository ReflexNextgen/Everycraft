package org.lwjgl.glfw;

import org.lwjgl.system.Callback;

public abstract class GLFWWindowFocusCallback extends Callback implements GLFWWindowFocusCallbackI {
    public static GLFWWindowFocusCallback create(GLFWWindowFocusCallbackI f) {
        return new GLFWWindowFocusCallback() {
            @Override
            public void invoke(long window, boolean focused) {
                f.invoke(window, focused);
            }
        };
    }
}
