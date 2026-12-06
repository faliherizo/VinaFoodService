package ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Cette jambe du transfert est déjà au journal du site (deux décisions simultanées sur le même transfert) : 409, rien n'est écrit. */
public class TransfertDejaEcrit extends ConflitMetier {

    public static final String CODE = "inventaire.transfert.deja-ecrit";

    public TransfertDejaEcrit() {
        super(CODE);
    }
}
