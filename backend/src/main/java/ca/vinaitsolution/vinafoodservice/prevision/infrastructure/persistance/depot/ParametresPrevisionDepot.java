package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.ParametresPrevisionJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de prévision du tenant (ADR 0009) ; l'écriture conditionnelle est dans l'adaptateur (ADR 0040). */
public interface ParametresPrevisionDepot extends Repository<ParametresPrevisionJpa, UUID> {

    Optional<ParametresPrevisionJpa> findByLocataireId(UUID locataireId);

}
