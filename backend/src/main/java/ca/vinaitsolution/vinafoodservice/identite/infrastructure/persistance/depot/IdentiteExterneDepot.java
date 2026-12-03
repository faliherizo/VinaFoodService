package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.IdentiteExterneJpa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IdentiteExterneDepot extends JpaRepository<IdentiteExterneJpa, UUID> {

    Optional<IdentiteExterneJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    Optional<IdentiteExterneJpa> findByLocataireIdAndEmetteurAndSujetExterne(UUID locataireId, String emetteur, String sujetExterne);

    List<IdentiteExterneJpa> findFirst200ByLocataireIdAndUtilisateurIdOrderBySujetExterne(UUID locataireId, UUID utilisateurId);
}
