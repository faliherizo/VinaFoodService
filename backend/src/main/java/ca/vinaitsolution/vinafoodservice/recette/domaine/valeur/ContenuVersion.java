package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Contenu d'une version de recette (EF-03, EF-04, EF-06) : portionnement, préparation, ingrédients dans l'ordre (au plus
 * {@value #INGREDIENTS_MAX}) et ustensiles de service distincts (au plus {@value #USTENSILES_MAX}). Une même denrée peut revenir.
 */
public record ContenuVersion(Portionnement portionnement, Preparation preparation, List<Ingredient> ingredients,
                             List<UstensileService> ustensiles) {

    public static final int INGREDIENTS_MAX = 60;
    public static final int USTENSILES_MAX = 10;
    public static final String TROP_D_INGREDIENTS = "recette.ingredients.trop-nombreux";
    static final String TROP_D_USTENSILES = "recette.ustensiles.trop-nombreux";
    static final String USTENSILE_EN_DOUBLE = "recette.ustensile.en-double";

    public ContenuVersion {
        Objects.requireNonNull(portionnement, "portionnement");
        Objects.requireNonNull(preparation, "preparation");
        ingredients = List.copyOf(ingredients);
        ustensiles = List.copyOf(ustensiles);
        if (ingredients.size() > INGREDIENTS_MAX) {
            throw ValidationEchouee.surLeChamp("ingredients", TROP_D_INGREDIENTS);
        }
        if (ustensiles.size() > USTENSILES_MAX) {
            throw ValidationEchouee.surLeChamp("ustensiles", TROP_D_USTENSILES);
        }
        if (new HashSet<>(ustensiles.stream().map(UstensileService::ustensile).toList()).size() < ustensiles.size()) {
            throw ValidationEchouee.surLeChamp("ustensiles", USTENSILE_EN_DOUBLE);
        }
    }

    /** Contenu d'une recette qui vient de naître : ses portions de base seulement, sans perte ni ingrédient ni étape. */
    public static ContenuVersion initial(Portions portionsBase) {
        return new ContenuVersion(new Portionnement(portionsBase, Optional.empty(), Pertes.AUCUNE),
                new Preparation(Cuisson.NON_PRECISEE, MaintienQualite.NON_PRECISE, List.of()), List.of(), List.of());
    }

    /** Gabarit (EF-02) : au moins une composante substituable. */
    public boolean estGabarit() {
        return ingredients.stream().anyMatch(Ingredient::estSubstituable);
    }

    /**
     * Contenu effectif pour ces choix (EF-02) : chaque composante choisie prend la denrée retenue, les autres lignes restent ;
     * la recette ne change pas.
     *
     * @throws ValidationEchouee sur {@code substitution} si un rang n'existe pas ou si une denrée n'est pas prévue à ce rang
     */
    public ContenuVersion substituer(Substitutions choix) {
        if (choix.parRang().keySet().stream().anyMatch(rang -> rang > ingredients.size())) {
            throw ValidationEchouee.surLeChamp("substitution", Substitutions.RANG_INVALIDE);
        }
        List<Ingredient> effectifs = IntStream.rangeClosed(1, ingredients.size())
                .mapToObj(rang -> choix.pour(rang).map(ingredients.get(rang - 1)::substituer).orElse(ingredients.get(rang - 1))).toList();
        return new ContenuVersion(portionnement, preparation, effectifs, ustensiles);
    }

    /**
     * Vrai si ces choix s'appliquent à cette version (VF-89 : variante servie relue sur la version active) : chaque rang existe et
     * chaque denrée est prévue ou substitut de son rang. {@link #substituer} réussit alors.
     */
    public boolean admet(Substitutions choix) {
        return choix.parRang().entrySet().stream().allMatch(entree -> entree.getKey() <= ingredients.size()
                && ingredients.get(entree.getKey() - 1).admet(entree.getValue()));
    }

    /** Une version s'active si elle a au moins un ingrédient et une étape. */
    public boolean estComplet() {
        return !ingredients.isEmpty() && !preparation.etapes().isEmpty();
    }
}
