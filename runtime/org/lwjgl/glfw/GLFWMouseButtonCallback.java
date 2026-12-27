package org.lwjgl.glfw;

import org.lwjgl.system.Callback;

public abstract class GLFWMouseButtonCallback extends Callback implements GLFWMouseButtonCallbackI {
    public static GLFWMouseButtonCallback create(GLFWMouseButtonCallbackI f) {
        return new GLFWMouseButtonCallback() {
            @Override
            public void invoke(long window, int button, int action, int mods) {
                f.invoke(window, button, action, mods);
            }
        };
    }
}
