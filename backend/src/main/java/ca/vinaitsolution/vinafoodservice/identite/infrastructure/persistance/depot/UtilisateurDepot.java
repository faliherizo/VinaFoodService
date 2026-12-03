package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.UtilisateurJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UtilisateurDepot extends JpaRepository<UtilisateurJpa, UUID> {

    Optional<UtilisateurJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    Optional<UtilisateurJpa> findByLocataireIdAndSujet(UUID locataireId, String sujet);

    Page<UtilisateurJpa> findByLocataireIdOrderBySujet(UUID locataireId, Pageable page);

    long countByLocataireIdAndEstActifTrue(UUID locataireId);
}
