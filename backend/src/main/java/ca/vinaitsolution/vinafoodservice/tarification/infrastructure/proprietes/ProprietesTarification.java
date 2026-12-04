package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Objects;

/**
 * Réglages de la tarification. {@code attenteMaximaleChargement} borne l'attente du verrou des chargements d'un même fournisseur
 * (VF-03c) : 15 s par défaut, au moins 1 ms, car PostgreSQL lit {@code lock_timeout = 0} comme une attente illimitée.
 */
@ConfigurationProperties("vinafood.tarification")
public record ProprietesTarification(Duration attenteMaximaleChargement) {

    public static final Duration ATTENTE_DEFAUT = Duration.ofSeconds(15);

    public ProprietesTarification {
        attenteMaximaleChargement = Objects.requireNonNullElse(attenteMaximaleChargement, ATTENTE_DEFAUT);
        if (attenteMaximaleChargement.toMillis() < 1) {
            throw new IllegalArgumentException("vinafood.tarification.attente-maximale-chargement doit valoir au moins 1 ms");
        }
    }
}
