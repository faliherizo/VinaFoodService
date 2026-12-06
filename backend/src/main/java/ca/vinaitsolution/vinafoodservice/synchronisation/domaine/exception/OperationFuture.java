package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Saisie datée après l'instant du serveur, au-delà de la tolérance d'horloge : l'horloge de la tablette est fausse. */
public class OperationFuture extends RegleMetierViolee {

    public static final String CODE = "synchronisation.operation.future";

    public OperationFuture() {
        super(CODE);
    }
}
