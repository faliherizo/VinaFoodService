package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.jpa.ProfilTableauJpa;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Profils du tableau de bord du tenant ; la RLS reste le second rideau. */
public interface ProfilTableauDepot extends JpaRepository<ProfilTableauJpa, ProfilTableauJpa.Cle> {

    List<ProfilTableauJpa> findByLocataireIdOrderByPrioriteAscNomAsc(UUID locataireId, Pageable borne);

    /** Ligne verrouillée jusqu'à la fin de la transaction : deux remplacements concurrents se sérialisent sur la version. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM ProfilTableauJpa p WHERE p.locataireId = :locataire AND p.id = :id")
    Optional<ProfilTableauJpa> verrouiller(@Param("locataire") UUID locataire, @Param("id") UUID id);
}
