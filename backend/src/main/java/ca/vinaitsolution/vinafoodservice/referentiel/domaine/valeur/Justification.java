package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Finalité documentée qui justifie la collecte d'un identifiant sensible (nécessité, Contrat 10.15.03 a). */
public record Justification(String texte) {

    static final int LONGUEUR_MINIMALE = 10;
    static final int LONGUEUR_MAXIMALE = 500;
    static final String INVALIDE = "referentiel.type-identifiant.justification-invalide";

    public Justification {
        if (texte == null || texte.strip().length() < LONGUEUR_MINIMALE || texte.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("justification", INVALIDE);
        }
        texte = texte.strip();
    }
}
