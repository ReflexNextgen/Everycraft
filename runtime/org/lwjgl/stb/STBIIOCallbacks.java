package org.lwjgl.stb;

import org.lwjgl.system.MemoryStack;

public class STBIIOCallbacks {
    STBIReadCallbackI read;
    STBISkipCallbackI skip;
    STBIEOFCallbackI eof;

    public static STBIIOCallbacks mallocStack(MemoryStack s) {
        return new STBIIOCallbacks();
    }

    public STBIIOCallbacks read(STBIReadCallbackI c) {
        read = c;
        return this;
    }

    public STBIIOCallbacks skip(STBISkipCallbackI c) {
        skip = c;
        return this;
    }

    public STBIIOCallbacks eof(STBIEOFCallbackI c) {
        eof = c;
        return this;
    }
}
