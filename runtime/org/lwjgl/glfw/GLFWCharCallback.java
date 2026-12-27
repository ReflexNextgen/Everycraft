package org.lwjgl.glfw;

import org.lwjgl.system.Callback;

public abstract class GLFWCharCallback extends Callback implements GLFWCharCallbackI {
    public static GLFWCharCallback create(GLFWCharCallbackI f) {
        return new GLFWCharCallback() {
            @Override
            public void invoke(long window, int c) {
                f.invoke(window, c);
            }
        };
    }
}
