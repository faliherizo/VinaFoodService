package ca.vinaitsolution.vinafoodservice.tarification.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/**
 * Les contrats en cours des sites d'un périmètre comptent plus de fournisseurs que la borne de lecture (VF-87, ressources bornées) :
 * 422. La lecture échoue plutôt que de tronquer, car une liste de fournisseurs visibles tronquée cacherait des listes de prix sans le
 * dire.
 */
public class FournisseursVisiblesTropNombreux extends RegleMetierViolee {

    public static final String CODE = "tarification.portee.fournisseurs-trop-nombreux";

    public FournisseursVisiblesTropNombreux() {
        super(CODE);
    }
}
