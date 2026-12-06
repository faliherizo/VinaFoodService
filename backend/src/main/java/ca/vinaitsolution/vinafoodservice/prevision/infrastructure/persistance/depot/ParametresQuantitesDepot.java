package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.ParametresQuantitesJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Paramètres des quantités recommandées du tenant (ADR 0009) ; l'écriture conditionnelle est dans l'adaptateur (ADR 0040). */
public interface ParametresQuantitesDepot extends Repository<ParametresQuantitesJpa, UUID> {

    Optional<ParametresQuantitesJpa> findByLocataireId(UUID locataireId);
}
