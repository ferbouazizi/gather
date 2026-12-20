package com.gather.app.util;

import java.util.regex.Pattern;

/** Small pure calculations and checks, without Android classes, so that unit tests can run them directly. */
public final class Rules {
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}");

    private Rules() { }

    public static boolean validEmail(String s) {
        return EMAIL.matcher(s).matches();
    }

    /** Same rule as the server (backend/src/bootstrap.php, strong_password). */
    public static boolean strongPassword(String s) {
        return s.length() >= 8 && s.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72
                && s.chars().anyMatch(Character::isLetter) && s.chars().anyMatch(Character::isDigit);
    }

    public static int percent(int part, int total) {
        return total <= 0 ? 0 : Math.round(100f * part / total);
    }

    /** "Feriel Bououazizi" -> "FB" */
    public static String initials(String name) {
        StringBuilder b = new StringBuilder();
        for (String word : name.trim().split("\\s+")) {
            if (!word.isEmpty() && b.codePointCount(0, b.length()) < 2) {
                b.appendCodePoint(word.codePointAt(0));
            }
        }
        return b.toString().toUpperCase();
    }

    /** For a narrow row: "Institut Supérieur de Gestion de Tunis (ISG Tunis)" -> "ISG Tunis". */
    public static String shortName(String university) {
        int open = university == null ? -1 : university.lastIndexOf('(');
        return open < 0 || !university.endsWith(")") ? university : university.substring(open + 1, university.length() - 1);
    }

    /** Two letters for an organization: "IEEE ISG Student Branch" -> "IE" (an acronym), "Debate Circle" -> "DC". */
    public static String mark(String name) {
        String first = name.trim().split("\\s+")[0];
        boolean acronym = first.length() > 1 && first.equals(first.toUpperCase());
        return acronym ? first.substring(0, 2) : initials(name);
    }

    /** Accent- and case-insensitive search: "evenement" finds "Événement". */
    public static boolean contains(String search, String... texts) {
        String needle = simplify(search);
        for (String t : texts) {
            if (t != null && simplify(t).contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static String simplify(String s) {
        return java.text.Normalizer.normalize(s.trim(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase();
    }

    public static String normalizeUrl(String url) {
        String u = url.trim();
        if (!u.startsWith("http://") && !u.startsWith("https://")) {
            u = "http://" + u;
        }
        return u.endsWith("/") ? u : u + "/";
    }
}
