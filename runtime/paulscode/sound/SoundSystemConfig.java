package paulscode.sound;

public class SoundSystemConfig {
    public static final Object THREAD_SYNC = new Object();

    public static void setLogger(SoundSystemLogger l) {}

    public static void addLibrary(Class<?> c) throws SoundSystemException {}

    public static void setCodec(String s, Class<?> c) throws SoundSystemException {}

    public static void setSoundFilesPackage(String s) {}

    public static void setNumberNormalChannels(int n) {}
}
