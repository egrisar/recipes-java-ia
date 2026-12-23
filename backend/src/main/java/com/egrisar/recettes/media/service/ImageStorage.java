package com.egrisar.recettes.media.service;

/**
 * Stockage des fichiers média. Implémentation locale en développement ; un adaptateur
 * compatible S3 sera ajouté pour la production (décision T6).
 */
public interface ImageStorage {

    void put(String key, byte[] content);

    byte[] get(String key);

    void delete(String key);
}
