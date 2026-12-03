package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/**
 * La personne appartient à plus de groupes que la plateforme n'en lit (ADR 0045) : ses rôles ne peuvent pas être établis, l'accès est
 * refusé. Rendu seulement après un mot de passe juste (aucune énumération) ; ce n'est pas une panne de l'annuaire.
 */
public class TropDeGroupesAnnuaire extends AccesInterdit {

    public static final String CODE = "identite.annuaire.trop-de-groupes";

    public TropDeGroupesAnnuaire() {
        super(CODE);
    }
}
