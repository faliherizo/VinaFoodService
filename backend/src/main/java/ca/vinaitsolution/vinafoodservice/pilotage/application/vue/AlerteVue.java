package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAlerte;

import java.util.Objects;

/** Alerte lue (EF-47) : l'alerte calculée, le nom de son site et son état selon le dernier accusé. */
public record AlerteVue(Alerte alerte, String nomSite, EtatAlerte etat) {

    public AlerteVue {
        Objects.requireNonNull(alerte, "alerte");
        Objects.requireNonNull(nomSite, "nomSite");
        Objects.requireNonNull(etat, "etat");
    }
}
