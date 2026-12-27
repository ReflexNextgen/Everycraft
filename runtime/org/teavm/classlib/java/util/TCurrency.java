package org.teavm.classlib.java.util;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class TCurrency implements java.io.Serializable {
    private static final Map<String, TCurrency> all = new HashMap<>();
    private final String code;

    private TCurrency(String code) {
        this.code = code;
    }

    public static TCurrency getInstance(String code) {
        if (code.length() != 3) throw new IllegalArgumentException(code);
        return all.computeIfAbsent(code, TCurrency::new);
    }

    public static TCurrency getInstance(TLocale l) {
        return getInstance("USD");
    }

    public static Set<TCurrency> getAvailableCurrencies() {
        return new HashSet<>(all.values());
    }

    public String getCurrencyCode() {
        return code;
    }

    public String getSymbol() {
        return code.equals("USD") ? "$" : code;
    }

    public String getSymbol(TLocale l) {
        return getSymbol();
    }

    public int getDefaultFractionDigits() {
        return code.equals("JPY") ? 0 : 2;
    }

    public int getNumericCode() {
        return code.equals("USD") ? 840 : 0;
    }

    public String getDisplayName() {
        return code;
    }

    public String getDisplayName(TLocale l) {
        return code;
    }

    @Override
    public String toString() {
        return code;
    }
}
