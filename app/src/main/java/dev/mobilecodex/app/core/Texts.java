package dev.mobilecodex.app.core;

import java.util.Map;

/** Translation is explicit at UI/error construction sites; never applied to file or model content. */
public final class Texts {
    private record Catalog(boolean korean, Map<String, String> translations, Map<String, String> source) {}
    private static volatile Catalog catalog = new Catalog(true, Map.of(), Map.of());
    private Texts() {}
    public static void configure(boolean korean, Map<String, String> english) {
        configure(korean ? "ko" : "en", english, Map.of());
    }
    public static void configure(String language, Map<String, String> english, Map<String, String> chinese) {
        var reverse = new java.util.HashMap<String, String>();
        english.forEach((key, value) -> reverse.putIfAbsent(value, key));
        var translations = new java.util.HashMap<>(english);
        if (language.startsWith("zh")) translations.putAll(chinese);
        catalog = new Catalog(language.equals("ko"), Map.copyOf(translations), Map.copyOf(reverse));
    }
    public static String t(String text) {
        if (text == null) return null;
        Catalog c = catalog;
        String key = c.source.getOrDefault(text, text);
        return c.korean ? key : c.translations.getOrDefault(key, text);
    }
}
