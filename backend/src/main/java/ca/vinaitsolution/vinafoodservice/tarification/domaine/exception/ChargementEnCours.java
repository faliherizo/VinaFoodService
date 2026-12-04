package ca.vinaitsolution.vinafoodservice.tarification.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Un autre chargement du même fournisseur tient le verrou au-delà du délai d'attente (VF-03c) : rien n'est conservé, 409. */
public class ChargementEnCours extends ConflitMetier {

    public static final String CODE = "tarification.liste.chargement-en-cours";

    public ChargementEnCours() {
        super(CODE);
    }
}
