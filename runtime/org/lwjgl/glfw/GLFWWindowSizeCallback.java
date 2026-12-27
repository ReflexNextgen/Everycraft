package org.lwjgl.glfw;

import org.lwjgl.system.Callback;

public abstract class GLFWWindowSizeCallback extends Callback implements GLFWWindowSizeCallbackI {
    public static GLFWWindowSizeCallback create(GLFWWindowSizeCallbackI f) {
        return new GLFWWindowSizeCallback() {
            @Override
            public void invoke(long window, int w, int h) {
                f.invoke(window, w, h);
            }
        };
    }
}
