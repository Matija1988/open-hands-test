package com.example.christmas.web;

public final class Urls {

    private Urls() {
    }

    /** Linear scan: a regex such as {@code /+$} backtracks quadratically on long runs of slashes. */
    public static String stripTrailingSlashes(String value) {
        int end = value.length();
        while (end > 0 && value.charAt(end - 1) == '/') {
            end--;
        }
        return value.substring(0, end);
    }
}
