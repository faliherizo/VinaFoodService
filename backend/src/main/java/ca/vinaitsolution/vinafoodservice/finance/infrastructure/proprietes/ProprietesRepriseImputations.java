package ca.vinaitsolution.vinafoodservice.finance.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Passage planifié de la file de reprise des imputations (VF-41, ADR 0169) : actif par défaut, toutes les minutes (la cadence des
 * essais, 1 à 16 minutes, est portée par le domaine). Coupé dans les essais automatisés, qui déclenchent le passage eux-mêmes.
 */
@ConfigurationProperties("vinafood.finance.reprise-imputations")
public record ProprietesRepriseImputations(boolean active, Duration intervalle) {

    public ProprietesRepriseImputations {
        intervalle = intervalle == null || intervalle.isNegative() || intervalle.isZero() ? Duration.ofMinutes(1) : intervalle;
    }
}
