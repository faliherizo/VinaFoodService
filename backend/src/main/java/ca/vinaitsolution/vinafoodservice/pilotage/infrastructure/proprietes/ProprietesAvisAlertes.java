package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Passage planifié des avis d'alertes (VF-50, ADR 0178) : actif par défaut, toutes les 15 minutes. Coupé dans les essais
 * automatisés, qui déclenchent le passage eux-mêmes.
 */
@ConfigurationProperties("vinafood.pilotage.avis-alertes")
public record ProprietesAvisAlertes(boolean active, Duration intervalle) {

    public ProprietesAvisAlertes {
        intervalle = intervalle == null || intervalle.isNegative() || intervalle.isZero() ? Duration.ofMinutes(15) : intervalle;
    }
}
