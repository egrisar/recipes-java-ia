package com.egrisar.recettes.common.text;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Normalisation des noms de référentiel : minuscules, sans accents, espaces réduits.
 * Sert à l'unicité et à la recherche insensible à la casse et aux accents.
 */
public final class TextNormalizer {

    private TextNormalizer() {
    }

    public static String normalize(String value) {
        String decomposed = Normalizer.normalize(value.trim(), Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }
}
