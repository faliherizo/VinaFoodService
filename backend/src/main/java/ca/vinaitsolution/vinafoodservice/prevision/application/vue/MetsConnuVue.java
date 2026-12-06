package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;

import java.util.Objects;

/** Mets du bottin vu de la prévision (VF-18) : nom et type de plat de sa version active. */
public record MetsConnuVue(String nom, TypePlatId type) {

    public MetsConnuVue {
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(type, "type");
    }
}
