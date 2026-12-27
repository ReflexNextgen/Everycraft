package org.lwjgl.glfw;

import org.lwjgl.system.Callback;

public abstract class GLFWDropCallback extends Callback implements GLFWDropCallbackI {
    public static GLFWDropCallback create(GLFWDropCallbackI f) {
        return new GLFWDropCallback() {
            @Override
            public void invoke(long window, int count, long names) {
                f.invoke(window, count, names);
            }
        };
    }
}
