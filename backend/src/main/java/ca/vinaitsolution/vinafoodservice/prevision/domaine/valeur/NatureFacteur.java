package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/**
 * Nature d'un facteur déclaré (VF-16, CA-3) : elle désigne le catalogue du tenant où se choisit son type, jamais un type lui-même
 * (ADR 0005), et la source sous laquelle il est expliqué.
 */
public enum NatureFacteur {
    TRAVAUX(SourceFacteur.TRAVAUX),
    EVENEMENT(SourceFacteur.EVENEMENT);

    static final String INCONNUE = "prevision.facteur.nature-inconnue";

    private final SourceFacteur source;

    NatureFacteur(SourceFacteur source) {
        this.source = source;
    }

    public SourceFacteur source() {
        return source;
    }

    /** @throws ValidationEchouee sur le champ {@code nature} pour un nom absent ou inconnu */
    public static NatureFacteur depuis(String nom) {
        return Arrays.stream(values()).filter(nature -> nature.name().equals(nom)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("nature", INCONNUE));
    }
}
