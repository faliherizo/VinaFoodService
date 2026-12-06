package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/**
 * Ce que le chef propose de servir : un mets du bottin, en portions, ou une denrée du catalogue, dans son unité principale (gâteau,
 * breuvages, denrées : EF-57).
 */
public enum NatureArticle {
    METS,
    DENREE;

    static final String INCONNUE = "traiteur.proposition.nature-inconnue";

    /** @throws ValidationEchouee sur {@code champ} si la nature est absente ou inconnue */
    public static NatureArticle lire(String saisie, String champ) {
        return Arrays.stream(values()).filter(nature -> nature.name().equals(saisie)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp(champ, INCONNUE));
    }
}
