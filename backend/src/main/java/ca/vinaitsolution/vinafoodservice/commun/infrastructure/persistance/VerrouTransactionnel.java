package ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance;

import java.time.Duration;

/**
 * Verrou applicatif exclusif, nommé par une clé qui ne correspond à aucune ligne : sérialise « lire puis écrire » (numérotation,
 * plafond, prix en vigueur, coût moyen) entre instances de l'API. Il est libéré à la fin de la transaction, validée ou annulée. En
 * {@code READ COMMITTED}, ce qui est lu après la prise voit ce que le détenteur précédent a validé. Prendre deux fois la même clé
 * dans une transaction ne bloque pas. Mécanisme propre à chaque SGBD (ADR 0189).
 */
public interface VerrouTransactionnel {

    /**
     * Attend la fin de la transaction qui tient la clé.
     *
     * @throws IllegalStateException hors transaction
     */
    void prendre(CleVerrou cle);

    /**
     * Attend au plus {@code attente} ; cette borne ne s'applique pas à la suite de la transaction.
     *
     * @throws VerrouIndisponible       si la clé est encore tenue passé ce délai ; la transaction doit alors être abandonnée
     * @throws IllegalArgumentException si l'attente vaut moins d'une milliseconde
     * @throws IllegalStateException    hors transaction
     */
    void prendre(CleVerrou cle, Duration attente);
}
