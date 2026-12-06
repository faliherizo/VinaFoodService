package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.CommandeJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Commandes du tenant : requêtes dérivées filtrées explicitement par tenant (ADR 0009). */
public interface CommandeDepot extends Repository<CommandeJpa, CommandeJpa.Cle> {

    Optional<CommandeJpa> findByLocataireIdAndId(UUID locataireId, UUID id);
}
