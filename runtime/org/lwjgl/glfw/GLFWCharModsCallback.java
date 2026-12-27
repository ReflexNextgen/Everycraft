package org.lwjgl.glfw;

import org.lwjgl.system.Callback;

public abstract class GLFWCharModsCallback extends Callback implements GLFWCharModsCallbackI {
    public static GLFWCharModsCallback create(GLFWCharModsCallbackI f) {
        return new GLFWCharModsCallback() {
            @Override
            public void invoke(long window, int c, int mods) {
                f.invoke(window, c, mods);
            }
        };
    }
}
