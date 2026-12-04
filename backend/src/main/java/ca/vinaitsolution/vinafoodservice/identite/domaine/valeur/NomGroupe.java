package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Nom affiché d'un groupe provisionné ({@code displayName} SCIM), unique dans le tenant ; 1 à 256 caractères. */
public record NomGroupe(String valeur) {

    public static final String CHAMP = "displayName";
    static final String INVALIDE = "identite.scim.nom-groupe-invalide";
    static final int LONGUEUR_MAXIMALE = 256;

    public NomGroupe {
        if (valeur == null || valeur.isBlank() || valeur.strip().length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
        valeur = valeur.strip();
    }
}
