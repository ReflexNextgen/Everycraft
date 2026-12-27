package porter;

import java.lang.reflect.GenericArrayType;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class Generics {
    private final Class<?> owner;
    private final String s;
    private int at;

    private Generics(Class<?> owner, String s) {
        this.owner = owner;
        this.s = s;
    }

    static Type sup(Class<?> c) {
        String g = Sigs.get(c.getName());
        return g == null ? c.getSuperclass() : new Generics(c, g).all().get(0);
    }

    static Type[] itf(Class<?> c) {
        String g = Sigs.get(c.getName());
        if (g == null) return c.getInterfaces();
        List<Type> l = new Generics(c, g).all();
        return l.subList(1, l.size()).toArray(new Type[0]);
    }

    private List<Type> all() {
        if (s.charAt(0) == '<') {
            int d = 0;
            do {
                char k = s.charAt(at++);
                d += k == '<' ? 1 : k == '>' ? -1 : 0;
            } while (d > 0);
        }
        List<Type> l = new ArrayList<>();
        while (at < s.length()) l.add(type());
        return l;
    }

    private Type type() {
        char k = s.charAt(at++);
        switch (k) {
            case 'T':
                {
                    int e = s.indexOf(';', at);
                    String n = s.substring(at, e);
                    at = e + 1;
                    for (Class<?> c = owner; c != null; c = c.getDeclaringClass())
                        for (TypeVariable<?> v : c.getTypeParameters())
                            if (v.getName().equals(n)) return v;
                    return Object.class;
                }
            case '[':
                {
                    Type t = type();
                    return t instanceof Class
                            ? java.lang.reflect.Array.newInstance((Class<?>) t, 0).getClass()
                            : new Arr(t);
                }
            case '*':
                return new Wild(Object.class, null);
            case '+':
                return new Wild(type(), null);
            case '-':
                return new Wild(Object.class, type());
            case 'L':
                {
                    StringBuilder n = new StringBuilder();
                    List<Type> args = new ArrayList<>();
                    for (char c; (c = s.charAt(at++)) != ';'; ) {
                        if (c == '<') {
                            args.clear();
                            while (s.charAt(at) != '>') args.add(type());
                            at++;
                        } else n.append(c == '.' ? '$' : c == '/' ? '.' : c);
                    }
                    Class<?> raw = Sigs.type(n.toString());
                    return args.isEmpty() ? raw : new Par(raw, args.toArray(new Type[0]));
                }
            default:
                return k == 'I'
                        ? int.class
                        : k == 'J'
                                ? long.class
                                : k == 'Z'
                                        ? boolean.class
                                        : k == 'B'
                                                ? byte.class
                                                : k == 'S'
                                                        ? short.class
                                                        : k == 'C'
                                                                ? char.class
                                                                : k == 'F'
                                                                        ? float.class
                                                                        : double.class;
        }
    }

    private static final class Par implements ParameterizedType {
        private final Class<?> raw;
        private final Type[] args;

        Par(Class<?> raw, Type[] args) {
            this.raw = raw;
            this.args = args;
        }

        public Type[] getActualTypeArguments() {
            return args.clone();
        }

        public Type getRawType() {
            return raw;
        }

        public Type getOwnerType() {
            return raw.getDeclaringClass();
        }

        public boolean equals(Object o) {
            return o instanceof ParameterizedType
                    && ((ParameterizedType) o).getRawType() == raw
                    && Arrays.equals(args, ((ParameterizedType) o).getActualTypeArguments());
        }

        public int hashCode() {
            return raw.hashCode() ^ Arrays.hashCode(args);
        }

        public String toString() {
            StringBuilder b = new StringBuilder(raw.getName()).append('<');
            for (int i = 0; i < args.length; i++)
                b.append(i == 0 ? "" : ", ")
                        .append(
                                args[i] instanceof Class
                                        ? ((Class<?>) args[i]).getName()
                                        : args[i].toString());
            return b.append('>').toString();
        }
    }

    private static final class Arr implements GenericArrayType {
        private final Type of;

        Arr(Type of) {
            this.of = of;
        }

        public Type getGenericComponentType() {
            return of;
        }

        public boolean equals(Object o) {
            return o instanceof GenericArrayType
                    && of.equals(((GenericArrayType) o).getGenericComponentType());
        }

        public int hashCode() {
            return of.hashCode();
        }
    }

    private static final class Wild implements WildcardType {
        private final Type up, low;

        Wild(Type up, Type low) {
            this.up = up;
            this.low = low;
        }

        public Type[] getUpperBounds() {
            return new Type[] {up};
        }

        public Type[] getLowerBounds() {
            return low == null ? new Type[0] : new Type[] {low};
        }

        public boolean equals(Object o) {
            return o instanceof WildcardType
                    && Arrays.equals(getUpperBounds(), ((WildcardType) o).getUpperBounds())
                    && Arrays.equals(getLowerBounds(), ((WildcardType) o).getLowerBounds());
        }

        public int hashCode() {
            return up.hashCode();
        }
    }
}
