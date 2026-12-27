package org.lwjgl.glfw;

import org.lwjgl.system.Callback;

public abstract class GLFWFramebufferSizeCallback extends Callback
        implements GLFWFramebufferSizeCallbackI {
    public static GLFWFramebufferSizeCallback create(GLFWFramebufferSizeCallbackI f) {
        return new GLFWFramebufferSizeCallback() {
            @Override
            public void invoke(long window, int w, int h) {
                f.invoke(window, w, h);
            }
        };
    }
}
