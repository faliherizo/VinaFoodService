package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Le fournisseur n'a aucun contrat non échu qui dessert le site au jour de la livraison : refus écrit (422). */
public class FournisseurSansContrat extends RegleMetierViolee {

    public static final String CODE = "approvisionnement.commande.fournisseur-sans-contrat";

    public FournisseurSansContrat() {
        super(CODE);
    }
}
