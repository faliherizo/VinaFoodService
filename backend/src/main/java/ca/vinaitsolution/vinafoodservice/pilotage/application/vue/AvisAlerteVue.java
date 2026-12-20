package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;

import java.util.Objects;
import java.util.Optional;

/** Avis et nom de son site (vide si le site n'existe plus) (VF-50). */
public record AvisAlerteVue(AvisAlerte avis, Optional<String> nomSite) {

    public AvisAlerteVue {
        Objects.requireNonNull(avis, "avis");
        Objects.requireNonNull(nomSite, "nomSite");
    }
}
