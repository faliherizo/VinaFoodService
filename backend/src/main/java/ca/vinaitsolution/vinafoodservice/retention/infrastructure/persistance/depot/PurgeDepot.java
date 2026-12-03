package ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.jpa.PurgeJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface PurgeDepot extends JpaRepository<PurgeJpa, PurgeJpa.Cle> {

    @Query("SELECT p FROM PurgeJpa p WHERE p.locataireId = :locataire ORDER BY p.executeeLe DESC, p.id")
    Page<PurgeJpa> recentes(@Param("locataire") UUID locataire, Pageable page);
}
