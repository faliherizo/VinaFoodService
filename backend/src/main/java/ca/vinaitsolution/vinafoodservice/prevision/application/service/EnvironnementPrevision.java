package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;

import java.util.Objects;

/** Site consultable et horloge de la prévision des présences (VF-16). */
public record EnvironnementPrevision(SiteLisible site, Horloge horloge) {

    public EnvironnementPrevision {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(horloge, "horloge");
    }
}
