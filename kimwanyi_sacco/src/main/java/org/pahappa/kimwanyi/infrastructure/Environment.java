package org.pahappa.kimwanyi.infrastructure;

/** Settings and credentials come from the environment, so none are committed. */
public final class Environment {

    private Environment() {
    }

    public static String get(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    public static String require(String name) {
        String value = get(name, null);
        if (value == null) {
            throw new IllegalArgumentException("Set the " + name + " environment variable");
        }
        return value;
    }
}
