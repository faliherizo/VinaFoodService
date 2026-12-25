package ca.vinaitsolution.vinafoodservice.cout.application.vue;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Coût publié d'une variante servie (VF-89) : la recette, les choix demandés, l'état de la variante sur la version active
 * ({@code APPLICABLE}, {@code NON_PREVUE}, {@code SANS_VERSION_ACTIVE}) et son coût, présent seulement si elle s'applique.
 */
public record CoutVariantePublieVue(UUID recetteId, Map<Integer, UUID> choix, String etat, Optional<CoutPublieVue> cout) {

    public CoutVariantePublieVue {
        Objects.requireNonNull(recetteId, "recetteId");
        choix = Map.copyOf(choix);
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(cout, "cout");
    }
}
