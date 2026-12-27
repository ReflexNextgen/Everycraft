package org.lwjgl.glfw;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.StructBuffer;

import java.nio.ByteBuffer;

public class GLFWImage {
    public static Buffer mallocStack(int n, MemoryStack s) {
        return new Buffer(n);
    }

    public static Buffer malloc(int n) {
        return new Buffer(n);
    }

    public static class Buffer extends StructBuffer<GLFWImage, Buffer> {
        Buffer(int n) {
            super(1, n);
        }

        @Override
        public GLFWImage get(int i) {
            return new GLFWImage();
        }

        public Buffer width(int w) {
            return this;
        }

        public Buffer height(int h) {
            return this;
        }

        public Buffer pixels(ByteBuffer b) {
            return this;
        }
    }
}
