package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.TransfertJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Transferts du tenant : requêtes dérivées filtrées explicitement par tenant (ADR 0009). */
public interface TransfertDepot extends Repository<TransfertJpa, TransfertJpa.Cle> {

    Optional<TransfertJpa> findByLocataireIdAndId(UUID locataireId, UUID id);
}
