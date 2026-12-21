package ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/**
 * Un lot désigné pour un transfert n'est plus en stock au site émetteur, ou pas pour la quantité désignée, lu sous le verrou du site
 * (VF-58, ADR 0185) : 409. Le module appelant a déjà refusé, champ par champ, ce que sa lecture préalable montrait ; ce refus couvre
 * une sortie concurrente.
 */
public class LotInsuffisant extends ConflitMetier {

    public static final String CODE = "inventaire.transfert.lot-insuffisant";

    public LotInsuffisant() {
        super(CODE);
    }
}
