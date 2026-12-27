package org.teavm.classlib.java.nio;

import org.teavm.interop.Address;
import org.teavm.runtime.heap.Heap;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class TNative {
    public static int base(Buffer b) {
        return TNativeBufferUtil.getAddress((TBuffer) (Object) b).toInt();
    }

    public static ByteBuffer wrap(int at, int n) {
        TByteBufferWasmGC b =
                new TByteBufferWasmGC(null, null, 0, null, Address.fromInt(at), n, false);
        b.limit = n;
        return ((ByteBuffer) (Object) b).order(ByteOrder.nativeOrder());
    }

    public static int alloc(int n) {
        Address a = Heap.alloc(Math.max(n, 16));
        if (a == null) throw new OutOfMemoryError("native memory");
        return a.toInt();
    }

    public static void free(int at) {
        if (at != 0) Heap.release(Address.fromInt(at));
    }
}
