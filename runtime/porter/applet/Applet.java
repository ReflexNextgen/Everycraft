package porter.applet;

import porter.awt.Panel;
import porter.net.URL;

public class Applet extends Panel {
    public void init() {}

    public void start() {}

    public void stop() {}

    public void destroy() {}

    public boolean isActive() {
        return true;
    }

    public String getParameter(String s) {
        if (s.equals("username")) return porter.JS.name();
        if (s.equals("sessionid")) return "-";
        return null;
    }

    public URL getDocumentBase() {
        return new URL("web", "http://www.minecraft.net/game/");
    }

    public URL getCodeBase() {
        return new URL("web", "http://www.minecraft.net/game/");
    }
}
