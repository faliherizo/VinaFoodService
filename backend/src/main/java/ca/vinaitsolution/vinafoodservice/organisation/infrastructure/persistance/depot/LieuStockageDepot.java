package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa.LieuStockageJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Toujours filtré par tenant ; la RLS reste le second rideau. */
public interface LieuStockageDepot extends Repository<LieuStockageJpa, LieuStockageJpa.Cle> {

    List<LieuStockageJpa> findByLocataireIdAndInstallationIdOrderByDescriptionCode(UUID locataireId, UUID installationId, Limit limite);
}
