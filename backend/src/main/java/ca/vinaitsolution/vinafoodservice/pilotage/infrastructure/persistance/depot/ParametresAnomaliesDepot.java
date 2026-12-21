package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.ParametresAnomaliesJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de la détection d'anomalies du tenant (une ligne au plus). */
public interface ParametresAnomaliesDepot extends Repository<ParametresAnomaliesJpa, UUID> {

    Optional<ParametresAnomaliesJpa> findByLocataireId(UUID locataireId);

    /** Premiers paramètres du tenant : 0 ligne si une autre écriture les a déjà insérés. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into ParametresAnomaliesJpa (locataireId, version, modifiePar, modifieLe)
            values (:#{#parametres.locataireId()}, :#{#parametres.version()}, :#{#parametres.modifiePar()}, :#{#parametres.modifieLe()})
            on conflict (locataireId) do nothing""")
    int inserer(@Param("parametres") ParametresAnomaliesJpa premiers);

    /** Écriture conditionnelle (ADR 0040) : 0 ligne si la version lue est dépassée. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ParametresAnomaliesJpa p set p.version = :#{#parametres.version()}, p.modifiePar = :#{#parametres.modifiePar()},
              p.modifieLe = :#{#parametres.modifieLe()}
            where p.locataireId = :#{#parametres.locataireId()} and p.version = :versionLue""")
    int mettreAJour(@Param("parametres") ParametresAnomaliesJpa nouveaux, @Param("versionLue") long versionLue);
}
