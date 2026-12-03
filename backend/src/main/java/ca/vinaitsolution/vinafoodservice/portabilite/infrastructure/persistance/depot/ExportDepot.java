package ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.persistance.jpa.ExportJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ExportDepot extends JpaRepository<ExportJpa, ExportJpa.Cle> {

    @Query("SELECT e FROM ExportJpa e WHERE e.locataireId = :locataire ORDER BY e.demandeeLe DESC, e.id")
    Page<ExportJpa> recents(@Param("locataire") UUID locataire, Pageable page);
}
