package com.egrisar.recettes.auth.service;

public record TokenPair(String accessToken, String refreshToken, long expiresInSeconds) {
}
