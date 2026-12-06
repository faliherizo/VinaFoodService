package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationRecue;

/**
 * Journal d'idempotence des saisies rejouées, clé {@code (locataire, operation)} (ADR 0102) : la réservation s'inscrit dans l'unité
 * de travail de la saisie, elle disparaît avec elle si la saisie est refusée.
 */
public interface OperationsSynchroniseesRepository {

    /** Vrai si la clé est nouvelle (la saisie est à appliquer) ; faux si elle est déjà inscrite (doublon). */
    boolean reserver(LocataireId locataire, OperationRecue operation);
}
