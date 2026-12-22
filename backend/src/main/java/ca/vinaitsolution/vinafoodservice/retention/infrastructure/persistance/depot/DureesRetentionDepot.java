package ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.jpa.DureesRetentionJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Clé = tenant ; la RLS reste le second rideau. En HQL (ADR 0189). */
public interface DureesRetentionDepot extends Repository<DureesRetentionJpa, UUID> {

    Optional<DureesRetentionJpa> findById(UUID locataire);

    /**
     * Crée la ligne du tenant, sans durée, si elle manque : deux premières définitions concurrentes n'en insèrent qu'une, la seconde
     * attend la première puis n'écrit rien.
     */
    @Modifying
    @Query("insert into DureesRetentionJpa (locataireId, durees, archivages) values (:locataire, '{}', '{}') "
            + "on conflict (locataireId) do nothing")
    void initialiser(@Param("locataire") UUID locataire);
}
