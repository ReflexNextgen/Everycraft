package org.lwjgl.glfw;

import org.lwjgl.system.Callback;

public abstract class GLFWScrollCallback extends Callback implements GLFWScrollCallbackI {
    public static GLFWScrollCallback create(GLFWScrollCallbackI f) {
        return new GLFWScrollCallback() {
            @Override
            public void invoke(long window, double x, double y) {
                f.invoke(window, x, y);
            }
        };
    }
}
