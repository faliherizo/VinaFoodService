package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ListePrixJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Listes de prix du tenant : requêtes dérivées filtrées explicitement par tenant (ADR 0009). */
public interface ListePrixDepot extends Repository<ListePrixJpa, ListePrixJpa.Cle> {

    Optional<ListePrixJpa> findByLocataireIdAndId(UUID locataireId, UUID id);
}
