package org.lwjgl.opengl;

import org.lwjgl.system.Callback;

public abstract class GLDebugMessageARBCallback extends Callback
        implements GLDebugMessageARBCallbackI {
    public static GLDebugMessageARBCallback create(GLDebugMessageARBCallbackI f) {
        return new GLDebugMessageARBCallback() {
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
