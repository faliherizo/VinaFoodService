package ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/**
 * Une denrée congelée ne se retire pas du registre : son lot se consomme par les mouvements de l'inventaire (sortie, perte,
 * ajustement), par péremption la plus proche (ADR 0132) ; 409.
 */
public class RetraitParInventaire extends ConflitMetier {

    public static final String CODE = "inventaire.congelation.retrait-par-inventaire";

    public RetraitParInventaire() {
        super(CODE);
    }
}
