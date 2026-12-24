package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Repas dont on calcule le coût par convive (VF-89) : ses choix dans l'ordre servi — recette, type de plat s'il est connu, coût par
 * portion du mets servi s'il est chiffré — et, si la popularité du repas est estimée, la part prévue de chaque type de plat offert
 * (fraction de 0 à 1).
 */
public record RepasAChiffrer(List<Choix> choix, Optional<Map<TypePlatId, BigDecimal>> partsPrevues) {

    /** Un choix du repas, tel qu'il est servi. */
    public record Choix(RecetteId recette, Optional<TypePlatId> type, Optional<CoutMets> cout) {

        public Choix {
            Objects.requireNonNull(recette, "recette");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(cout, "cout");
        }
    }

    public RepasAChiffrer {
        choix = List.copyOf(choix);
        partsPrevues = Objects.requireNonNull(partsPrevues, "partsPrevues").map(Map::copyOf);
    }

    /** Recettes des choix, dans l'ordre servi. */
    public List<RecetteId> recettes() {
        return choix.stream().map(Choix::recette).toList();
    }
}
