package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/**
 * Nom affiché d'une pièce jointe (VF-41) : le dernier segment du nom reçu, sans caractère de contrôle, de 1 à {@value #LONGUEUR_MAX}
 * caractères. Il n'entre jamais dans la clé de stockage, faite des seuls identifiants.
 */
public record NomPieceJointe(String valeur) {

    public static final int LONGUEUR_MAX = 120;
    public static final String CHAMP = "nom";
    public static final String NOM_INVALIDE = "finance.piece-jointe.nom-invalide";

    public NomPieceJointe {
        if (valeur == null || valeur.isBlank() || valeur.length() > LONGUEUR_MAX || valeur.chars().anyMatch(Character::isISOControl)
                || valeur.contains("/") || valeur.contains("\\")) {
            throw ValidationEchouee.surLeChamp(CHAMP, NOM_INVALIDE);
        }
    }

    /** Nom reçu réduit à son dernier segment (un chemin de poste est ignoré), rogné. */
    public static NomPieceJointe saisi(String recu) {
        if (recu == null) {
            throw ValidationEchouee.surLeChamp(CHAMP, NOM_INVALIDE);
        }
        String dernier = recu.substring(Math.max(recu.lastIndexOf('/'), recu.lastIndexOf('\\')) + 1).strip();
        return new NomPieceJointe(dernier);
    }
}
