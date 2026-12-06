package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.LigneTransfertJpa;
import org.springframework.data.repository.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Lignes des transferts : par transfert, ou pour une page de transferts (ADR 0009). */
public interface LigneTransfertDepot extends Repository<LigneTransfertJpa, LigneTransfertJpa.Cle> {

    List<LigneTransfertJpa> findByLocataireIdAndTransfertIdOrderByRang(UUID locataireId, UUID transfertId);

    List<LigneTransfertJpa> findByLocataireIdAndTransfertIdInOrderByTransfertIdAscRangAsc(UUID locataireId, Collection<UUID> transferts);
}
