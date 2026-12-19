package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** Purge planifiée du journal des clés de la tablette (VF-40, ADR 0168) : active ou coupée, et sa cadence (une heure par défaut). */
@ConfigurationProperties("vinafood.synchronisation")
public record ProprietesSynchronisation(boolean purgeActive, Duration intervalle) {

    public ProprietesSynchronisation {
        intervalle = intervalle == null ? Duration.ofHours(1) : intervalle;
    }
}
