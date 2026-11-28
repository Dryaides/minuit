package dev.dryaides.minuit.internal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Json {
    private final String s;
    private int i;

    private Json(String s) {
        this.s = s;
    }

    public static Object parse(String text) {
        Json p = new Json(text == null ? "" : text);
        Object v = p.value();
        p.space();
        if (p.i != p.s.length()) {
            throw p.bad("text after the value");
        }
        return v;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> object(String text) {
        Object v = text == null || text.isEmpty() ? null : parse(text);
        return v instanceof Map ? (Map<String, Object>) v : new LinkedHashMap<>();
    }

    public static String str(Map<String, Object> m, String key, String fallback) {
        Object v = m.get(key);
        return v == null ? fallback : v instanceof Double d && d == Math.rint(d) ? Long.toString(d.longValue()) : String.valueOf(v);
    }

    public static int num(Map<String, Object> m, String key, int fallback) {
        Object v = m.get(key);
        if (v instanceof Double d) {
            return (int) Math.round(d);
        }
        if (v instanceof String t) {
            try {
                return (int) Math.round(Double.parseDouble(t.trim()));
            } catch (NumberFormatException e) {
                return fallback;
            }
        }
        return fallback;
    }

    public static boolean flag(Map<String, Object> m, String key, boolean fallback) {
        Object v = m.get(key);
        return v instanceof Boolean b ? b : v instanceof String t ? "true".equals(t) || "1".equals(t) : fallback;
    }

    @SuppressWarnings("unchecked")
    public static List<Object> list(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v instanceof List ? (List<Object>) v : List.of();
    }

    public static String write(Object v) {
        StringBuilder b = new StringBuilder();
        write(b, v);
        return b.toString();
    }

    private static void write(StringBuilder b, Object v) {
        if (v == null) {
            b.append("null");
        } else if (v instanceof String t) {
            quote(b, t);
        } else if (v instanceof Double d) {
            b.append(d == Math.rint(d) && Math.abs(d) < 1e15 ? Long.toString(d.longValue()) : d.toString());
        } else if (v instanceof Number || v instanceof Boolean) {
            b.append(v);
        } else if (v instanceof Map<?, ?> m) {
            b.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!first) {
                    b.append(',');
                }
                first = false;
                quote(b, String.valueOf(e.getKey()));
                b.append(':');
                write(b, e.getValue());
            }
            b.append('}');
        } else if (v instanceof Iterable<?> l) {
            b.append('[');
            boolean first = true;
            for (Object o : l) {
                if (!first) {
                    b.append(',');
                }
                first = false;
                write(b, o);
            }
            b.append(']');
        } else {
            quote(b, v.toString());
        }
    }

    private static void quote(StringBuilder b, String t) {
        b.append('"');
        for (int k = 0; k < t.length(); k++) {
            char c = t.charAt(k);
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                default -> {
                    if (c < 0x20) {
                        b.append("\\u").append(String.format("%04x", (int) c));
                    } else {
                        b.append(c);
                    }
                }
            }
        }
        b.append('"');
    }

    private IllegalArgumentException bad(String what) {
        return new IllegalArgumentException("JSON: " + what + " at " + this.i);
    }

    private void space() {
        while (this.i < this.s.length() && this.s.charAt(this.i) <= ' ') {
            this.i++;
        }
    }

    private Object value() {
        space();
        if (this.i >= this.s.length()) {
            throw bad("no value");
        }
        char c = this.s.charAt(this.i);
        if (c == '{') {
            this.i++;
            Map<String, Object> m = new LinkedHashMap<>();
            space();
            if (peek('}')) {
                return m;
            }
            do {
                space();
                String k = string();
                space();
                if (!peek(':')) {
                    throw bad("no colon");
                }
                m.put(k, value());
                space();
            } while (peek(','));
            if (!peek('}')) {
                throw bad("object not closed");
            }
            return m;
        }
        if (c == '[') {
            this.i++;
            List<Object> l = new ArrayList<>();
            space();
            if (peek(']')) {
                return l;
            }
            do {
                l.add(value());
                space();
            } while (peek(','));
            if (!peek(']')) {
                throw bad("list not closed");
            }
            return l;
        }
        if (c == '"') {
            return string();
        }
        if (word("true")) {
            return Boolean.TRUE;
        }
        if (word("false")) {
            return Boolean.FALSE;
        }
        if (word("null")) {
            return null;
        }
        int from = this.i;
        while (this.i < this.s.length() && "+-0123456789.eE".indexOf(this.s.charAt(this.i)) >= 0) {
            this.i++;
        }
        try {
            return Double.parseDouble(this.s.substring(from, this.i));
        } catch (NumberFormatException e) {
            throw bad("not a value");
        }
    }

    private boolean peek(char c) {
        if (this.i < this.s.length() && this.s.charAt(this.i) == c) {
            this.i++;
            return true;
        }
        return false;
    }

    private boolean word(String w) {
        if (this.s.startsWith(w, this.i)) {
            this.i += w.length();
            return true;
        }
        return false;
    }

    private String string() {
        if (!peek('"')) {
            throw bad("no string");
        }
        StringBuilder b = new StringBuilder();
        while (this.i < this.s.length()) {
            char c = this.s.charAt(this.i++);
            if (c == '"') {
                return b.toString();
            }
            if (c != '\\') {
                b.append(c);
                continue;
            }
            if (this.i >= this.s.length()) {
                break;
            }
            char e = this.s.charAt(this.i++);
            switch (e) {
                case 'n' -> b.append('\n');
                case 'r' -> b.append('\r');
                case 't' -> b.append('\t');
                case 'b' -> b.append('\b');
                case 'f' -> b.append('\f');
                case 'u' -> {
                    if (this.i + 4 > this.s.length()) {
                        throw bad("short escape");
                    }
                    b.append((char) Integer.parseInt(this.s.substring(this.i, this.i + 4), 16));
                    this.i += 4;
                }
                default -> b.append(e);
            }
        }
        throw bad("string not closed");
    }
}
