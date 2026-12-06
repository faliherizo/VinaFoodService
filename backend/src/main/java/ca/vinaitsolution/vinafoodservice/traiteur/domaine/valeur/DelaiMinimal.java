package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/**
 * Délai minimal entre le dépôt d'une demande et le service, en heures (0 à 720, soit 30 jours) : paramètre du tenant (ADR 0005),
 * 72 heures par défaut (maquette 20).
 */
public record DelaiMinimal(int heures) {

    public static final int PAR_DEFAUT = 72;
    static final int MAXIMUM = 720;
    static final String INVALIDE = "traiteur.parametres.delai-invalide";

    public DelaiMinimal {
        if (heures < 0 || heures > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("delaiMinimalHeures", INVALIDE);
        }
    }

    /** @throws ValidationEchouee si la saisie est absente ou hors bornes */
    public static DelaiMinimal lire(Integer saisie) {
        if (saisie == null) {
            throw ValidationEchouee.surLeChamp("delaiMinimalHeures", INVALIDE);
        }
        return new DelaiMinimal(saisie);
    }
}
