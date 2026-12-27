package porter.j.javax.sound.sampled;

import org.teavm.interop.Import;

import porter.JS;

import java.nio.ByteBuffer;

public class AudioSystem {
    @Import(module = "audio", name = "pcm")
    private static native void pcm(int a, int len, float rate, int channels, int big);

    @Import(module = "audio", name = "queued")
    private static native double queued();

    public static SourceDataLine getSourceDataLine(AudioFormat f) {
        return new Line(f);
    }

    private static final class Line implements SourceDataLine {
        private AudioFormat f;
        private int size = 8192;
        private ByteBuffer box = ByteBuffer.allocateDirect(1 << 16);

        Line(AudioFormat f) {
            this.f = f;
        }

        public void open(AudioFormat f, int size) {
            this.f = f;
            this.size = size;
        }

        public void open(AudioFormat f) {
            this.f = f;
        }

        public void start() {}

        public void stop() {}

        public void close() {}

        public void drain() {}

        public void flush() {}

        public int available() {
            return Math.max(0, size - (int) (queued() * f.getSampleRate()) * f.getFrameSize());
        }

        public int write(byte[] b, int off, int len) {
            box.clear();
            box.put(b, off, len);
            pcm(JS.address(box), len, f.getSampleRate(), f.getChannels(), f.isBigEndian() ? 1 : 0);
            return len;
        }
    }
}
