package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Ce qui manque au calcul : jours sans menu approuvé, repas sans prévision, recettes introuvables, ingrédients inconvertibles. */
public record LacunesReponse(List<LocalDate> joursSansMenu, List<RepasLacuneReponse> repasSansPrevision, List<UUID> recettesIntrouvables,
                             List<IngredientLacuneReponse> ingredientsInconvertibles) {

    /** Repas d'un jour. */
    public record RepasLacuneReponse(LocalDate jour, UUID typeRepasId) {
    }

    /** Ingrédient d'une recette sans conversion vers l'unité principale de sa denrée. */
    public record IngredientLacuneReponse(UUID recetteId, UUID denreeId) {
    }

    public LacunesReponse {
        joursSansMenu = List.copyOf(joursSansMenu);
        repasSansPrevision = List.copyOf(repasSansPrevision);
        recettesIntrouvables = List.copyOf(recettesIntrouvables);
        ingredientsInconvertibles = List.copyOf(ingredientsInconvertibles);
    }
}
