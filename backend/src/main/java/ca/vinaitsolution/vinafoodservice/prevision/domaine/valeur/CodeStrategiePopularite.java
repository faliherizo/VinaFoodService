package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/** Stratégies d'estimation de la popularité sélectionnables par le tenant (ADR 0104, 0126) ; le code est celui de l'API et de la base. */
public enum CodeStrategiePopularite {
    PARTS_OBSERVEES("parts-observees");

    static final String INCONNUE = "prevision.popularite.parametres.strategie-inconnue";

    private final String code;

    CodeStrategiePopularite(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    /** @throws ValidationEchouee sur le champ {@code strategie} pour un code absent ou inconnu */
    public static CodeStrategiePopularite depuis(String code) {
        return Arrays.stream(values()).filter(strategie -> strategie.code.equals(code)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("strategie", INCONNUE));
    }
}
