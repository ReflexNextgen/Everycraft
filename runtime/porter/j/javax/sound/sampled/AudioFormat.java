package porter.j.javax.sound.sampled;

public class AudioFormat {
    public static class Encoding {
        public static final Encoding PCM_SIGNED = new Encoding("PCM_SIGNED"),
                PCM_UNSIGNED = new Encoding("PCM_UNSIGNED"),
                ULAW = new Encoding("ULAW"),
                ALAW = new Encoding("ALAW");
        private final String name;

        public Encoding(String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private final Encoding encoding;
    private final float rate;
    private final int bits, channels;
    private final boolean big;

    public AudioFormat(float rate, int bits, int channels, boolean signed, boolean big) {
        encoding = signed ? Encoding.PCM_SIGNED : Encoding.PCM_UNSIGNED;
        this.rate = rate;
        this.bits = bits;
        this.channels = channels;
        this.big = big;
    }

    public Encoding getEncoding() {
        return encoding;
    }

    public float getSampleRate() {
        return rate;
    }

    public int getSampleSizeInBits() {
        return bits;
    }

    public int getChannels() {
        return channels;
    }

    public int getFrameSize() {
        return channels * bits / 8;
    }

    public float getFrameRate() {
        return rate;
    }

    public boolean isBigEndian() {
        return big;
    }
}
