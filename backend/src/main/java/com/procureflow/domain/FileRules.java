package com.procureflow.domain;

import java.util.Arrays;
import java.util.Map;

/** Upload validation: allow-listed types, size limit, and magic-byte check against the declared type. */
public final class FileRules {
    public static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Map<String, byte[]> MAGIC = Map.of(
            "application/pdf", new byte[]{'%', 'P', 'D', 'F', '-'},
            "image/png", new byte[]{(byte) 0x89, 'P', 'N', 'G'},
            "image/jpeg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});

    private FileRules() {}

    public static void validate(String contentType, byte[] content) {
        if (content.length == 0) throw new IllegalArgumentException("File is empty");
        if (content.length > MAX_BYTES) throw new IllegalArgumentException("File exceeds 5 MB");
        byte[] magic = contentType == null ? null : MAGIC.get(contentType);
        if (magic == null) throw new IllegalArgumentException("Only PDF, PNG and JPEG files are allowed");
        if (content.length < magic.length || !Arrays.equals(content, 0, magic.length, magic, 0, magic.length))
            throw new IllegalArgumentException("File content does not match its type");
    }

    /** Display name only; files are stored under a random name, never this one. */
    public static String safeName(String name) {
        if (name == null) return "document";
        String base = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
        base = base.replaceAll("[^A-Za-z0-9._ -]", "_").replaceAll("^\\.+", "");
        if (base.isBlank()) return "document";
        return base.length() > 150 ? base.substring(base.length() - 150) : base;
    }
}
