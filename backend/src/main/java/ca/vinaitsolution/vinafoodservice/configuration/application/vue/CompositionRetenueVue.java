package ca.vinaitsolution.vinafoodservice.configuration.application.vue;

import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.IndicateurTableau;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Composition retenue pour une personne (VF-52) : nom du profil qui la donne (vide : composition par défaut) et indicateurs. */
public record CompositionRetenueVue(Optional<String> profil, List<IndicateurTableau> indicateurs) {

    public CompositionRetenueVue {
        Objects.requireNonNull(profil, "profil");
        indicateurs = List.copyOf(indicateurs);
    }
}
