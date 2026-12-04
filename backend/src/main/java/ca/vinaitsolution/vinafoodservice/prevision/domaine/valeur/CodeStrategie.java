package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/** Stratégies de prévision sélectionnables par le tenant (ADR 0104) ; le code est celui de l'API et de la base. */
public enum CodeStrategie {
    CONTINGENTS("contingents"),
    CORRECTION_ECARTS("correction-ecarts");

    static final String INCONNUE = "prevision.parametres.strategie-inconnue";

    private final String code;

    CodeStrategie(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    /** @throws ValidationEchouee sur le champ {@code strategie} pour un code absent ou inconnu */
    public static CodeStrategie depuis(String code) {
        return Arrays.stream(values()).filter(strategie -> strategie.code.equals(code)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("strategie", INCONNUE));
    }
}
