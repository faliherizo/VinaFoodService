package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/** Quantité de denrée à laquelle se rapportent les valeurs nutritives (EF-30) : 100 g, ou une portion déclarée. */
public enum BaseNutritive {
    CENT_GRAMMES,
    PORTION;

    static final String INVALIDE = "catalogue.nutrition.base-invalide";

    /** @throws ValidationEchouee sur le champ {@code base} si le texte ne nomme aucune base */
    public static BaseNutritive lire(String texte) {
        return Arrays.stream(values()).filter(base -> base.name().equals(texte)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("base", INVALIDE));
    }
}
