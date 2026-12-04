package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/**
 * Nutriments du tableau de la valeur nutritive, base nord-américaine (EF-30), dans l'ordre de l'étiquette : invariant réglementaire
 * et non référentiel du tenant, parce que les recettes et les rapports les additionneront d'une denrée à l'autre. Les valeurs
 * quotidiennes de référence, elles, relèvent d'une stratégie ({@code PolitiqueValeursQuotidiennes}).
 */
public enum Nutriment {
    ENERGIE(UniteNutritive.KCAL),
    LIPIDES(UniteNutritive.G),
    LIPIDES_SATURES(UniteNutritive.G),
    LIPIDES_TRANS(UniteNutritive.G),
    CHOLESTEROL(UniteNutritive.MG),
    SODIUM(UniteNutritive.MG),
    GLUCIDES(UniteNutritive.G),
    FIBRES(UniteNutritive.G),
    SUCRES(UniteNutritive.G),
    PROTEINES(UniteNutritive.G),
    POTASSIUM(UniteNutritive.MG),
    CALCIUM(UniteNutritive.MG),
    FER(UniteNutritive.MG);

    static final String INCONNU = "catalogue.nutrition.nutriment-inconnu";

    private final UniteNutritive unite;

    Nutriment(UniteNutritive unite) {
        this.unite = unite;
    }

    public UniteNutritive unite() {
        return unite;
    }

    /** @throws ValidationEchouee sur le champ {@code nutriments} si le texte ne nomme aucun nutriment */
    public static Nutriment lire(String texte) {
        return Arrays.stream(values()).filter(nutriment -> nutriment.name().equals(texte)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("nutriments", INCONNU));
    }
}
