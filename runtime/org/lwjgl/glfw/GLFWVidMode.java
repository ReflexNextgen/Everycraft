package org.lwjgl.glfw;

import org.lwjgl.system.StructBuffer;

import porter.JS;

public class GLFWVidMode {
    public int width() {
        return JS.width();
    }

    public int height() {
        return JS.height();
    }

    public int redBits() {
        return 8;
    }

    public int greenBits() {
        return 8;
    }

    public int blueBits() {
        return 8;
    }

    public int refreshRate() {
        return 60;
    }

    public static class Buffer extends StructBuffer<GLFWVidMode, Buffer> {
        Buffer() {
            super(1, 1);
        }

        @Override
        public GLFWVidMode get(int i) {
            return new GLFWVidMode();
        }

        public int width() {
            return JS.width();
        }

        public int height() {
            return JS.height();
        }

        public int redBits() {
            return 8;
        }

        public int greenBits() {
            return 8;
        }

        public int blueBits() {
            return 8;
        }

        public int refreshRate() {
            return 60;
        }
    }
}
