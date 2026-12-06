package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;

import java.util.Objects;

/** Ce qu'un détecteur examine : le tenant, le site, les jours examinés et le réglage de son type par le tenant (EF-63). */
public record ContexteDetection(LocataireId locataire, SitePilotageVue site, FenetreDetection fenetre, ReglageAnomalie reglage) {

    public ContexteDetection {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(fenetre, "fenetre");
        Objects.requireNonNull(reglage, "reglage");
    }
}
