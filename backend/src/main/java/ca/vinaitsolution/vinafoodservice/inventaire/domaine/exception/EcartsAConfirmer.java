package ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une prise dont un compte hors seuil n'est pas confirmé ne se termine pas : recompter ou confirmer (EF-63, 409). */
public class EcartsAConfirmer extends ConflitMetier {

    public static final String CODE = "inventaire.prise.ecarts-a-confirmer";

    public EcartsAConfirmer() {
        super(CODE);
    }
}
