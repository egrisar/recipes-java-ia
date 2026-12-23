package com.egrisar.recettes.media.service;

import java.util.UUID;

/**
 * Convention de nommage des fichiers : une clé de base par image, suffixée -full.jpg et -thumb.jpg.
 */
public final class ImageFiles {

    private ImageFiles() {
    }

    public static String newBaseKey(String folder) {
        return folder + "/" + UUID.randomUUID();
    }

    public static String full(String baseKey) {
        return baseKey + "-full.jpg";
    }

    public static String thumb(String baseKey) {
        return baseKey + "-thumb.jpg";
    }
}
