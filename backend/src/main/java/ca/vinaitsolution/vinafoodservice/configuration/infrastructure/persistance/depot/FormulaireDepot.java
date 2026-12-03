package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.jpa.FormulaireJpa;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FormulaireDepot extends JpaRepository<FormulaireJpa, UUID> {

    Optional<FormulaireJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    List<FormulaireJpa> findByLocataireIdOrderByCodeAsc(UUID locataireId, Pageable borne);
}
