package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa;

import java.util.List;
import java.util.UUID;

/**
 * Variantes servies d'un repas telles qu'elles s'enregistrent (VF-89) : une entrée par substitution, en tableaux parallèles — mets,
 * rang d'ingrédient, denrée servie.
 */
public record VariantesColonnesJpa(List<UUID> recettes, List<Integer> rangs, List<UUID> denrees) {

    public static final VariantesColonnesJpa AUCUNE = new VariantesColonnesJpa(List.of(), List.of(), List.of());

    public VariantesColonnesJpa {
        recettes = List.copyOf(recettes);
        rangs = List.copyOf(rangs);
        denrees = List.copyOf(denrees);
        if (recettes.size() != rangs.size() || rangs.size() != denrees.size()) {
            throw new IllegalArgumentException("Colonnes des variantes de longueurs différentes");
        }
    }
}
