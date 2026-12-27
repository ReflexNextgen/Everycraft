package org.lwjgl.stb;

import org.lwjgl.system.Callback;

public abstract class STBIEOFCallback extends Callback implements STBIEOFCallbackI {
    public static STBIEOFCallback create(STBIEOFCallbackI f) {
        return new STBIEOFCallback() {
            @Override
            public int invoke(long user) {
                return f.invoke(user);
            }
        };
    }
}
