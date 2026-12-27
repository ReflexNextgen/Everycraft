package porter.j.java.util;

public final class StringJoiner {
    private final String sep, pre, post;
    private StringBuilder b;
    private String empty;

    public StringJoiner(CharSequence sep) {
        this(sep, "", "");
    }

    public StringJoiner(CharSequence sep, CharSequence pre, CharSequence post) {
        this.sep = sep.toString();
        this.pre = pre.toString();
        this.post = post.toString();
    }

    public StringJoiner setEmptyValue(CharSequence s) {
        empty = s.toString();
        return this;
    }

    public StringJoiner add(CharSequence s) {
        if (b == null) b = new StringBuilder();
        else b.append(sep);
        b.append(s);
        return this;
    }

    public StringJoiner merge(StringJoiner o) {
        return o.b == null ? this : add(o.b.toString());
    }

    public int length() {
        return toString().length();
    }

    @Override
    public String toString() {
        return b == null ? empty == null ? pre + post : empty : pre + b + post;
    }
}
