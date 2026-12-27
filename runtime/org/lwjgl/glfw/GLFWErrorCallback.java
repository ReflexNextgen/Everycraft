package org.lwjgl.glfw;

import org.lwjgl.system.Callback;

public abstract class GLFWErrorCallback extends Callback implements GLFWErrorCallbackI {
    public static GLFWErrorCallback create(GLFWErrorCallbackI f) {
        return new GLFWErrorCallback() {
            @Override
            public void invoke(int code, long text) {
                f.invoke(code, text);
            }
        };
    }
}
