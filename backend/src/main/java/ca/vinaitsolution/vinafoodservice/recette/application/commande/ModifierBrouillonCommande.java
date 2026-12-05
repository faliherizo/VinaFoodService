package ca.vinaitsolution.vinafoodservice.recette.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Contenu du brouillon tel que reçu (EF-03, EF-04, EF-06), saisi sur la version d'agrégat {@code versionLue} (ADR 0040). */
public record ModifierBrouillonCommande(LocataireId locataire, RecetteId recette, Saisie saisie, VersionAgregat versionLue,
                                        Acteur auteur) {

    /** Le contenu reçu, regroupé par section. */
    public record Saisie(Portionnement portionnement, Cuisson cuisson, Maintien maintien, Lignes lignes) {
    }

    /** Portions de base, portion servie, pertes. */
    public record Portionnement(Optional<Integer> portionsBase, Optional<Portion> portion, Optional<BigDecimal> pertePreparation,
                                Optional<BigDecimal> perteCuisson) {
    }

    /** Portion servie : valeur et unité. */
    public record Portion(Optional<BigDecimal> valeur, Optional<UUID> uniteId) {
    }

    /** Mode, temps de préparation et de cuisson, température. */
    public record Cuisson(Optional<UUID> modeId, Optional<Integer> tempsPreparation, Optional<Integer> tempsCuisson,
                          Optional<BigDecimal> temperature) {
    }

    /** Consigne, température et durée maximale de maintien de la qualité. */
    public record Maintien(Optional<String> consigne, Optional<BigDecimal> temperature, Optional<Integer> dureeMaximale) {
    }

    /** Ingrédients, étapes et ustensiles, dans l'ordre reçu. */
    public record Lignes(List<IngredientSaisi> ingredients, List<String> etapes, List<UstensileSaisi> ustensiles) {

        public Lignes {
            ingredients = List.copyOf(ingredients);
            etapes = List.copyOf(etapes);
            ustensiles = List.copyOf(ustensiles);
        }
    }

    /** Ingrédient reçu : denrée, quantité, unité, précision. */
    public record IngredientSaisi(Optional<UUID> denreeId, Optional<BigDecimal> quantite, Optional<UUID> uniteId,
                                  Optional<String> precision, List<SubstitutSaisi> substituts) {

        public IngredientSaisi {
            substituts = List.copyOf(substituts);
        }

        /** Ingrédient sans substitut. */
        public IngredientSaisi(Optional<UUID> denreeId, Optional<BigDecimal> quantite, Optional<UUID> uniteId, Optional<String> precision) {
            this(denreeId, quantite, uniteId, precision, List.of());
        }
    }

    /** Substitut reçu d'une composante (EF-02) : denrée, quantité et unité. */
    public record SubstitutSaisi(Optional<UUID> denreeId, Optional<BigDecimal> quantite, Optional<UUID> uniteId) {
    }

    /** Ustensile reçu et son nombre par portion. */
    public record UstensileSaisi(Optional<UUID> ustensileId, Optional<Integer> nombre) {
    }
}
