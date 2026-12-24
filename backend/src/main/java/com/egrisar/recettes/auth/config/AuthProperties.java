package com.egrisar.recettes.auth.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app.auth")
public record AuthProperties(
        @DefaultValue("PT15M") Duration accessTokenTtl,
        @DefaultValue("P30D") Duration refreshTokenTtl,
        @DefaultValue("PT15M") Duration verificationCodeTtl,
        @DefaultValue("true") boolean cookieSecure,
        @DefaultValue("50") int registerPerHour) {
}
