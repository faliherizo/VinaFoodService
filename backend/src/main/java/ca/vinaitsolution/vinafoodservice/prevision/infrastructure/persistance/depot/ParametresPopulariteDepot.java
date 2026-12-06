package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.ParametresPopulariteJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de la popularité du tenant (ADR 0009) ; l'écriture conditionnelle est dans l'adaptateur (ADR 0040). */
public interface ParametresPopulariteDepot extends Repository<ParametresPopulariteJpa, UUID> {

    Optional<ParametresPopulariteJpa> findByLocataireId(UUID locataireId);
}
