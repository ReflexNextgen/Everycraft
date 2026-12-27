package org.lwjgl.glfw;

import org.lwjgl.system.Callback;

public abstract class GLFWWindowPosCallback extends Callback implements GLFWWindowPosCallbackI {
    public static GLFWWindowPosCallback create(GLFWWindowPosCallbackI f) {
        return new GLFWWindowPosCallback() {
            @Override
            public void invoke(long window, int x, int y) {
                f.invoke(window, x, y);
            }
        };
    }
}
