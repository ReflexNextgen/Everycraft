package org.lwjgl.glfw;

import org.lwjgl.system.Callback;

public abstract class GLFWMonitorCallback extends Callback implements GLFWMonitorCallbackI {
    public static GLFWMonitorCallback create(GLFWMonitorCallbackI f) {
        return new GLFWMonitorCallback() {
            @Override
            public void invoke(long monitor, int event) {
                f.invoke(monitor, event);
            }
        };
    }
}
