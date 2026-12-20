package ca.vinaitsolution.vinafoodservice.configuration.application.vue;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Composition publiée (VF-52) : nom du profil qui la donne (vide : composition par défaut) et noms des indicateurs, dans l'ordre. */
public record CompositionTableauPublieeVue(Optional<String> profil, List<String> indicateurs) {

    public CompositionTableauPublieeVue {
        Objects.requireNonNull(profil, "profil");
        indicateurs = List.copyOf(indicateurs);
    }
}
