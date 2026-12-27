package porter.awt;

public class Container extends Component {
    private Component child;

    public void setLayout(LayoutManager l) {}

    public Component add(Component c) {
        child = c;
        c.addNotify();
        return c;
    }

    public void add(Component c, Object o) {
        add(c);
    }

    public Component add(String s, Component c) {
        return add(c);
    }

    public void removeAll() {
        if (child != null) child.removeNotify();
        child = null;
    }
}
