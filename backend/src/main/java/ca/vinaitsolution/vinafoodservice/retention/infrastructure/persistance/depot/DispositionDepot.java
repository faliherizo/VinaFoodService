package ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.jpa.DispositionJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

/** Spring Data JPA (ADR 0009) : requêtes toujours filtrées par tenant ; la RLS reste le second rideau. */
public interface DispositionDepot extends JpaRepository<DispositionJpa, DispositionJpa.Cle> {

    @Query("SELECT d FROM DispositionJpa d WHERE d.locataireId = :locataire ORDER BY d.demandeeLe DESC, d.id")
    Page<DispositionJpa> recentes(@Param("locataire") UUID locataire, Pageable page);
}
