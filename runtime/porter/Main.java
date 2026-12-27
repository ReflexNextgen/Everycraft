package porter;

import org.teavm.interop.Export;
import org.teavm.runtime.fs.VirtualFileSystemProvider;

public final class Main {
    public static void main(String[] a) {
        run();
        thread(0);
    }

    @Export(name = "porter_main")
    public static void run() {
        VirtualFileSystemProvider.setInstance(new Vfs());
        try {
            if (JS.name() == null) Sigs.touch();
            Launch.start(JS.name());
        } catch (Rt.Exit e) {
            System.out.println("stopped");
        } catch (Throwable e) {
            e.printStackTrace();
            JS.fail("The game failed to start: " + e);
        }
    }

    @Export(name = "porter_thread")
    public static void thread(int id) {
        Rt.run(id);
    }
}
