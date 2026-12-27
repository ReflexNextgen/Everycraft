package org.lwjgl.stb;

import org.lwjgl.system.Callback;

public abstract class STBIReadCallback extends Callback implements STBIReadCallbackI {
    public static STBIReadCallback create(STBIReadCallbackI f) {
        return new STBIReadCallback() {
            @Override
            public int invoke(long user, long data, int size) {
                return f.invoke(user, data, size);
            }
        };
    }
}
