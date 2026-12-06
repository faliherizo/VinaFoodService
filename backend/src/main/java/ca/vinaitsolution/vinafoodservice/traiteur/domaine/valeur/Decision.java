package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/** Décision du chef sur une demande en examen (BPMN P7). */
public enum Decision {
    ACCEPTER,
    REFUSER,
    DEMANDER_PRECISION;

    static final String INCONNUE = "traiteur.decision.inconnue";

    /** @throws ValidationEchouee sur « decision » si elle est absente ou inconnue */
    public static Decision lire(String saisie) {
        return Arrays.stream(values()).filter(decision -> decision.name().equals(saisie)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("decision", INCONNUE));
    }

    /** Le message au résident est-il exigé ? Un refus se motive ; une demande de précision dit laquelle. */
    public boolean exigeUnMessage() {
        return this != ACCEPTER;
    }
}
