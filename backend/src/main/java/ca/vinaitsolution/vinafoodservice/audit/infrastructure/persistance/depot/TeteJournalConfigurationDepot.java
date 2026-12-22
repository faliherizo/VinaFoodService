package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.jpa.TeteJournalConfigurationJpa;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface TeteJournalConfigurationDepot extends JpaRepository<TeteJournalConfigurationJpa, UUID> {

    /** Crée la tête vide du tenant si elle n'existe pas (deux premières écritures concurrentes : une seule insertion). */
    @Modifying(flushAutomatically = true)
    @Query("""
            insert into TeteJournalConfigurationJpa (locataireId, rang, empreinte) values (:locataire, 0, :empreinte)
            on conflict (locataireId) do nothing""")
    void initialiser(@Param("locataire") UUID locataire, @Param("empreinte") String empreinte);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TeteJournalConfigurationJpa t WHERE t.locataireId = :locataire")
    Optional<TeteJournalConfigurationJpa> verrouiller(@Param("locataire") UUID locataire);
}
