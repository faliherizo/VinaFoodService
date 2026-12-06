package ca.vinaitsolution.vinafoodservice.production.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** La perte a déjà été corrigée : seule l'écriture en vigueur (la dernière correction) se corrige. */
public class PerteDejaCorrigee extends ConflitMetier {

    public static final String CODE = "production.perte.deja-corrigee";

    public PerteDejaCorrigee() {
        super(CODE);
    }
}
