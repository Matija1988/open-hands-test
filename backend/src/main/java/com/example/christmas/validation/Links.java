package com.example.christmas.validation;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds web addresses in text a person wrote. Card text is read by someone else and names reach the
 * invitation email, so a link there is a phishing vector rather than decoration. The rule is a
 * heuristic: it looks for a scheme, a {@code www.} host, a dotted IPv4 address, or a host under a
 * known top-level domain, including the usual {@code [.]} and {@code hxxp} disguises.
 */
public final class Links {

    /** Generic top-level domains, including the cheap ones phishing leans on. */
    private static final Set<String> GENERIC_TLDS = Set.of(
            "com", "net", "org", "edu", "gov", "mil", "int", "info", "biz", "name", "pro", "mobi",
            "asia", "xyz", "online", "site", "shop", "store", "app", "dev", "io", "co", "me", "tv",
            "cc", "ly", "gl", "gd", "tk", "ml", "ga", "cf", "gq", "buzz", "top", "live", "link",
            "click", "fun", "icu", "space", "website", "blog", "page", "cloud", "host", "press",
            "wiki", "today", "world", "life", "zone", "plus", "club", "vip", "work", "art",
            "design", "email", "news", "media", "agency", "digital", "studio", "tech", "fit",
            "win", "bid", "download", "stream", "loan", "review", "party", "racing", "trade",
            "date", "faith", "cricket", "webcam", "kim", "pink", "red", "blue", "black", "green",
            "rest", "rocks", "social", "software", "support", "team", "tips", "tools", "town",
            "toys", "tube", "video", "works", "wtf", "chat", "church", "deals", "games", "gifts",
            "guru", "house", "kitchen", "land", "loans", "market", "money", "network", "ninja",
            "photo", "pics", "pizza", "place", "promo", "properties", "pub", "recipes", "rent",
            "repair", "report", "reviews", "run", "sale", "school", "science", "services", "shoes",
            "shopping", "show", "solar", "solutions", "styles", "supplies", "surgery", "systems",
            "tax", "taxi", "technology", "tennis", "theater", "tickets", "tires", "tours",
            "training", "travel", "university", "vacations", "ventures", "villas", "vision",
            "vodka", "vote", "voyage", "watch", "wedding", "wine", "yoga", "test", "example",
            "invalid");

    /** Country codes for the places a card is likely to be sent. */
    private static final Set<String> COUNTRY_TLDS = Set.of(
            "uk", "de", "fr", "hr", "ba", "rs", "si", "at", "ch", "it", "nl", "pl", "se", "no",
            "fi", "dk", "cz", "sk", "hu", "ro", "bg", "gr", "pt", "es", "ie", "be", "ca", "us",
            "au", "nz", "jp", "kr", "in", "br", "mx", "ar", "za", "tr", "ua", "by", "kz", "lt",
            "lv", "ee", "ru", "cn", "hk", "sg", "my", "th", "vn", "id", "ph", "pk", "il", "ae",
            "sa", "eg", "ma", "ng", "ke");

    private static final Pattern SCHEME = Pattern.compile(
            "(?:https?|ftps?|sftp|mailto|javascript|vbscript|data|file|blob):");
    private static final Pattern WWW_HOST = Pattern.compile("(?:^|[^\\p{L}\\p{N}])www\\d*\\.");
    private static final Pattern IPV4 = Pattern.compile(
            "(?<![\\d.])(?:\\d{1,3}\\.){3}\\d{1,3}(?![\\d.])");
    private static final Pattern HOST = Pattern.compile(
            "(?<![\\p{L}\\p{N}.-])"
                    + "(?:[\\p{L}\\p{N}](?:[\\p{L}\\p{N}-]{0,61}[\\p{L}\\p{N}])?\\.)+"
                    + "([\\p{L}]{2,24})"
                    + "(?![\\p{L}\\p{N}-])");
    private static final Pattern INVISIBLE = Pattern.compile("[\\u00AD\\u200B-\\u200F\\u2060\\uFEFF]");

    private Links() {
    }

    public static boolean contains(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String normalised = normalise(text);
        if (SCHEME.matcher(normalised).find()
                || WWW_HOST.matcher(normalised).find()
                || IPV4.matcher(normalised).find()) {
            return true;
        }
        Matcher host = HOST.matcher(normalised);
        while (host.find()) {
            String tld = host.group(1);
            if (GENERIC_TLDS.contains(tld) || COUNTRY_TLDS.contains(tld)
                    || tld.startsWith("xn--")) {
                return true;
            }
        }
        return false;
    }

    private static String normalise(String text) {
        String flat = INVISIBLE.matcher(text.toLowerCase(Locale.ROOT)).replaceAll("");
        flat = flat.replace("[.]", ".").replace("(.)", ".").replace("{.}", ".")
                .replace("[dot]", ".").replace("(dot)", ".").replace("{dot}", ".");
        return flat.replace("hxxp", "http");
    }
}
