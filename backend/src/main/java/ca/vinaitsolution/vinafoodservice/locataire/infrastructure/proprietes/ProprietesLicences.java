package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** Relevé planifié des licences (ENF-16, ADR 0114) : actif ou non, et sa cadence (une heure par défaut, un relevé par jour). */
@ConfigurationProperties("vinafood.licences")
public record ProprietesLicences(boolean releveActif, Duration intervalle) {

    public ProprietesLicences {
        intervalle = intervalle == null ? Duration.ofHours(1) : intervalle;
    }
}
