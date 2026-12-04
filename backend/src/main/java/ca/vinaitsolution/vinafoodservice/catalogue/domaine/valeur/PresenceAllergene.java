package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/**
 * Présence d'un allergène dans une denrée : valeur du domaine, et non référentiel du tenant, parce qu'elle reprend la distinction
 * de l'étiquetage (« contient » ou mise en garde « peut contenir ») sur laquelle les recettes calculeront leurs allergènes (VF-04).
 */
public enum PresenceAllergene {
    /** L'allergène est un ingrédient de la denrée. */
    CONTIENT,
    /** Traces possibles, déclarées par une mise en garde (« peut contenir »). */
    TRACES;

    static final String INVALIDE = "catalogue.allergene.presence-invalide";

    /** @throws ValidationEchouee sur le champ {@code allergenes} si le texte ne nomme aucune présence */
    public static PresenceAllergene lire(String texte) {
        return Arrays.stream(values()).filter(presence -> presence.name().equals(texte)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("allergenes", INVALIDE));
    }
}
