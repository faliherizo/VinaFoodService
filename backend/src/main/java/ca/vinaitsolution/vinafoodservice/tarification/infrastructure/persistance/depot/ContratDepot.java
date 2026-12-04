package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ContratJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Contrats du tenant : requêtes dérivées filtrées explicitement par tenant (ADR 0009). */
public interface ContratDepot extends Repository<ContratJpa, ContratJpa.Cle> {

    Optional<ContratJpa> findByLocataireIdAndId(UUID locataireId, UUID id);
}
