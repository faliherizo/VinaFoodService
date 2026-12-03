package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Rétention des sauvegardes déclarée par l'exploitation (MT-09 b, ADR 0017) : l'attestation de destruction annonce leur expiration.
 * 35 jours par défaut.
 */
@ConfigurationProperties("vinafood.sauvegardes")
public record ProprietesSauvegardes(Duration retention) {

    public ProprietesSauvegardes {
        retention = retention == null ? Duration.ofDays(35) : retention;
    }
}
