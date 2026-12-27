package org.lwjgl.system;

import java.util.ArrayList;
import java.util.List;

public abstract class Callback implements NativeResource, Pointer {
    private static final List<Callback> ALL = new ArrayList<>();
    private int id;

    public static Callback get(long id) {
        return ALL.get((int) id - 1);
    }

    @Override
    public void free() {
        if (id != 0) ALL.set(id - 1, null);
        id = 0;
    }

    @Override
    public long address() {
        if (id == 0) {
            id = ALL.indexOf(null) + 1;
            if (id == 0) {
                ALL.add(this);
                id = ALL.size();
            } else ALL.set(id - 1, this);
        }
        return id;
    }
}
