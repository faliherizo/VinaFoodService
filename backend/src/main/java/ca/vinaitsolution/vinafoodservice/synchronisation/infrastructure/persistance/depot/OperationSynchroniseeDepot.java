package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationRecue;
import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.jpa.OperationSynchroniseeJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Journal d'idempotence des saisies rejouées. */
public interface OperationSynchroniseeDepot extends Repository<OperationSynchroniseeJpa, UUID> {

    /**
     * Inscrit la clé si elle est nouvelle ; deux rejeux simultanés de la même clé se sérialisent sur la clé primaire : le second
     * attend la fin du premier et n'insère rien s'il a abouti. Le nombre de lignes insérées tranche.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "INSERT INTO synchronisation.operation (locataire_id, id, type, auteur, saisie_le, recue_le) "
            + "VALUES (:locataire, :#{#operation.id().valeur()}, :#{#operation.type().name()}, :#{#operation.auteur().sujet()}, "
            + ":#{#operation.saisieLe()}, :#{#operation.recueLe()}) ON CONFLICT (locataire_id, id) DO NOTHING",
            nativeQuery = true)
    int reserver(@Param("locataire") UUID locataire, @Param("operation") OperationRecue operation);

    Optional<OperationSynchroniseeJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    /** Efface au plus {@code borne} clés du tenant reçues avant {@code avant}, les plus anciennes d'abord (index de réception). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "DELETE FROM synchronisation.operation WHERE locataire_id = :locataire AND id IN (SELECT id FROM "
            + "synchronisation.operation WHERE locataire_id = :locataire AND recue_le < :avant ORDER BY recue_le LIMIT :borne)",
            nativeQuery = true)
    int purger(@Param("locataire") UUID locataire, @Param("avant") Instant avant, @Param("borne") int borne);
}
