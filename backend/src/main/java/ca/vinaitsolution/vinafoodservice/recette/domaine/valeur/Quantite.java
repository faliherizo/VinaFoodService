package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Quantité d'un ingrédient ou d'une portion dans une unité du tenant (ADR 0103) : strictement positive, au plus
 * {@code 100 000}, au plus 3 décimales ; jamais de flottant.
 */
public record Quantite(BigDecimal valeur, UniteId unite) {

    static final String INGREDIENT_INVALIDE = "recette.ingredient.quantite-invalide";
    static final String PORTION_INVALIDE = "recette.portion.invalide";
    private static final BigDecimal MILLIEME = new BigDecimal("0.001");
    private static final Decimaux.Borne INGREDIENT = new Decimaux.Borne(MILLIEME, new BigDecimal("100000"), 3);
    private static final Decimaux.Borne PORTION = new Decimaux.Borne(MILLIEME, new BigDecimal("10000"), 3);

    public Quantite {
        Objects.requireNonNull(unite, "unite");
        if (!Decimaux.estAdmis(valeur, INGREDIENT)) {
            throw new IllegalArgumentException("Quantité hors bornes");
        }
        valeur = Decimaux.canonique(valeur);
    }

    /** @throws ValidationEchouee sur {@code ingredients} si la quantité saisie est absente ou hors bornes */
    public static Quantite dIngredient(BigDecimal saisie, UniteId unite) {
        return lire(saisie, unite, INGREDIENT, "ingredients");
    }

    /** @throws ValidationEchouee sur {@code portion} si la portion servie est hors de ]0 ; 10 000] */
    public static Quantite dePortion(BigDecimal saisie, UniteId unite) {
        return lire(saisie, unite, PORTION, "portion");
    }

    private static Quantite lire(BigDecimal saisie, UniteId unite, Decimaux.Borne borne, String champ) {
        if (!Decimaux.estAdmis(saisie, borne)) {
            throw ValidationEchouee.surLeChamp(champ, "portion".equals(champ) ? PORTION_INVALIDE : INGREDIENT_INVALIDE);
        }
        return new Quantite(saisie, unite);
    }
}
