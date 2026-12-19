package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationRecue;

import java.time.Instant;

/**
 * Journal d'idempotence des saisies rejouées, clé {@code (locataire, operation)} (ADR 0102) : la réservation s'inscrit dans l'unité
 * de travail de la saisie, elle disparaît avec elle si la saisie est refusée. Les clés devenues inutiles sont purgées (ADR 0168).
 */
public interface OperationsSynchroniseesRepository {

    /** Vrai si la clé est nouvelle (la saisie est à appliquer) ; faux si elle est déjà inscrite (doublon). */
    boolean reserver(LocataireId locataire, OperationRecue operation);

    /**
     * Efface au plus {@code borne} clés du tenant reçues avant {@code avant}, les plus anciennes d'abord.
     *
     * @return le nombre de clés effacées
     */
    int purger(LocataireId locataire, Instant avant, int borne);
}
