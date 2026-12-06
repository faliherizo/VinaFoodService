package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.PresenceReelleRepository;

import java.util.Objects;

/**
 * Ce qu'une recommandation de quantités réunit en plus de ses sources (VF-18) : les stratégies offertes, la prévision des présences
 * (VF-16) et les présences réelles saisies (consommation observée).
 */
public record EnvironnementQuantites(PolitiquesQuantites strategies, PrevisionSite presences, PresenceReelleRepository reelles) {

    public EnvironnementQuantites {
        Objects.requireNonNull(strategies, "strategies");
        Objects.requireNonNull(presences, "presences");
        Objects.requireNonNull(reelles, "reelles");
    }
}
