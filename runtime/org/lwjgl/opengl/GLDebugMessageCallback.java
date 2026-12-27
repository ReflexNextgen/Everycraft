package org.lwjgl.opengl;

import org.lwjgl.system.Callback;

public abstract class GLDebugMessageCallback extends Callback implements GLDebugMessageCallbackI {
    public static GLDebugMessageCallback create(GLDebugMessageCallbackI f) {
        return new GLDebugMessageCallback() {
            @Override
            public void invoke(
                    int source,
                    int type,
                    int id,
                    int severity,
                    int length,
                    long message,
                    long user) {
                f.invoke(source, type, id, severity, length, message, user);
            }
        };
    }
}
