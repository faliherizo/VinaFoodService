package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/**
 * Le produit substitué appartient à une denrée déjà attendue dans la réception, ou déjà substituée à un autre article (VF-91) : 409.
 * Une denrée n'entre qu'une fois en inventaire par réception ; ce qui est livré d'une denrée commandée se constate sur son article.
 */
public class SubstitutDejaAttendu extends ConflitMetier {

    public static final String CODE = "approvisionnement.reception.substitut-deja-attendu";

    public SubstitutDejaAttendu() {
        super(CODE);
    }
}
