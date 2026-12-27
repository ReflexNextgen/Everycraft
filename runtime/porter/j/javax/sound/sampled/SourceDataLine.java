package porter.j.javax.sound.sampled;

public interface SourceDataLine {
    void open(AudioFormat f, int size);

    void open(AudioFormat f);

    void start();

    void stop();

    void close();

    void drain();

    void flush();

    int available();

    int write(byte[] b, int off, int len);
}
