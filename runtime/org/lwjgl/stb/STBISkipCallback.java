package org.lwjgl.stb;

import org.lwjgl.system.Callback;

public abstract class STBISkipCallback extends Callback implements STBISkipCallbackI {
    public static STBISkipCallback create(STBISkipCallbackI f) {
        return new STBISkipCallback() {
            @Override
            public void invoke(long user, int n) {
                f.invoke(user, n);
            }
        };
    }
}
