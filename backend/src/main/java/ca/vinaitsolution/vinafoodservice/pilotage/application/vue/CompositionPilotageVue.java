package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Composition du tableau de bord de la personne (VF-52) : nom du profil du tenant qui la donne (vide : composition par défaut) et
 * noms des indicateurs retenus, dans l'ordre.
 */
public record CompositionPilotageVue(Optional<String> profil, List<String> indicateurs) {

    public CompositionPilotageVue {
        Objects.requireNonNull(profil, "profil");
        indicateurs = List.copyOf(indicateurs);
    }
}
