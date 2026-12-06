package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/** Ce qui est perdu : un mets (en portions) ou une denrée (dans son unité principale). Invariant du domaine. */
public enum NatureObjetPerte {
    METS,
    DENREE;

    static final String INCONNUE = "production.perte.nature-inconnue";

    /** @throws ValidationEchouee sur {@code objet.nature} si la saisie ne nomme aucune nature */
    public static NatureObjetPerte depuis(String saisie) {
        return Arrays.stream(values()).filter(nature -> nature.name().equals(saisie)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("objet.nature", INCONNUE));
    }
}
