package org.lwjgl.glfw;

import org.lwjgl.system.Callback;

public abstract class GLFWCursorPosCallback extends Callback implements GLFWCursorPosCallbackI {
    public static GLFWCursorPosCallback create(GLFWCursorPosCallbackI f) {
        return new GLFWCursorPosCallback() {
            @Override
            public void invoke(long window, double x, double y) {
                f.invoke(window, x, y);
            }
        };
    }
}
