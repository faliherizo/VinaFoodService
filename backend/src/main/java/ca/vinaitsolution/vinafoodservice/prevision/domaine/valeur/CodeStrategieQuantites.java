package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/** Stratégies de recommandation des quantités par mets sélectionnables par le tenant (ADR 0104, 0138) ; code de l'API et de la base. */
public enum CodeStrategieQuantites {
    PARTS_PREVUES("parts-prevues"),
    CONSOMMATION_OBSERVEE("consommation-observee");

    static final String INCONNUE = "prevision.quantites.parametres.strategie-inconnue";

    private final String code;

    CodeStrategieQuantites(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    /** @throws ValidationEchouee sur le champ {@code strategie} pour un code absent ou inconnu */
    public static CodeStrategieQuantites depuis(String code) {
        return Arrays.stream(values()).filter(strategie -> strategie.code.equals(code)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("strategie", INCONNUE));
    }
}
