package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.CanalFournisseurJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Canaux d'envoi des fournisseurs du tenant (ADR 0009). */
public interface CanalFournisseurDepot extends Repository<CanalFournisseurJpa, CanalFournisseurJpa.Cle> {

    Optional<CanalFournisseurJpa> findByLocataireIdAndFournisseurId(UUID locataireId, UUID fournisseurId);
}
