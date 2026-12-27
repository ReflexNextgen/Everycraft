package paulscode.sound;

import java.util.HashMap;

public class Library {
    final HashMap<String, Source> sources = new HashMap<>();

    public HashMap<String, Source> getSources() {
        return sources;
    }
}
