package ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/**
 * Un transfert sortirait plus que le stock théorique d'une denrée au site émetteur, lu sous son verrou (VF-23, EF-63) : 409. Le
 * module appelant a déjà refusé, champ par champ, ce que sa lecture préalable montrait ; ce refus couvre une sortie concurrente.
 */
public class StockInsuffisant extends ConflitMetier {

    public static final String CODE = "inventaire.transfert.stock-insuffisant";

    public StockInsuffisant() {
        super(CODE);
    }
}
