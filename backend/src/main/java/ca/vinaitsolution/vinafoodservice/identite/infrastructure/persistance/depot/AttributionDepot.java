package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.AttributionJpa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttributionDepot extends JpaRepository<AttributionJpa, UUID> {

    Optional<AttributionJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    List<AttributionJpa> findFirst200ByLocataireIdAndUtilisateurId(UUID locataireId, UUID utilisateurId);
}
