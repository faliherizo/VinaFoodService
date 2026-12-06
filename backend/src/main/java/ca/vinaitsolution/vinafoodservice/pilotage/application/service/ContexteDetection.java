package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Ce qu'un détecteur examine : le tenant, les sites — lus ensemble, en une lecture par source (VF-34b, ADR 0163) —, les jours
 * examinés, le réglage de son type par le tenant (EF-63) et les références de la détection, lues une fois.
 */
public record ContexteDetection(LocataireId locataire, List<SitePilotageVue> sites, FenetreDetection fenetre, ReglageAnomalie reglage,
                                ReferencesDetection references) {

    public ContexteDetection {
        Objects.requireNonNull(locataire, "locataire");
        sites = List.copyOf(sites);
        Objects.requireNonNull(fenetre, "fenetre");
        Objects.requireNonNull(reglage, "reglage");
        Objects.requireNonNull(references, "references");
    }

    /** Identifiants des sites examinés. */
    public Set<UUID> identifiants() {
        return sites.stream().map(SitePilotageVue::id).collect(Collectors.toSet());
    }
}
