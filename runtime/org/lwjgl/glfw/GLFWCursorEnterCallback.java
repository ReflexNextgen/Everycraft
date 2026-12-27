package org.lwjgl.glfw;

import org.lwjgl.system.Callback;

public abstract class GLFWCursorEnterCallback extends Callback implements GLFWCursorEnterCallbackI {
    public static GLFWCursorEnterCallback create(GLFWCursorEnterCallbackI f) {
        return new GLFWCursorEnterCallback() {
            @Override
            public void invoke(long window, boolean in) {
                f.invoke(window, in);
            }
        };
    }
}
