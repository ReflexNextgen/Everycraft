package org.lwjgl.stb;

import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Pointer;

public class STBTTFontinfo implements NativeResource, Pointer {
    public static STBTTFontinfo create() {
        return new STBTTFontinfo();
    }

    public static STBTTFontinfo malloc() {
        return new STBTTFontinfo();
    }

    @Override
    public void free() {}

    @Override
    public long address() {
        return 1;
    }
}
