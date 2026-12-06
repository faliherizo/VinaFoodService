package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.ChargeInterneJpa;
import org.springframework.data.repository.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Charges internes du tenant : par transfert, ou pour une page de transferts (ADR 0009). */
public interface ChargeInterneDepot extends Repository<ChargeInterneJpa, ChargeInterneJpa.Cle> {

    Optional<ChargeInterneJpa> findByLocataireIdAndTransfertId(UUID locataireId, UUID transfertId);

    List<ChargeInterneJpa> findByLocataireIdAndTransfertIdIn(UUID locataireId, Collection<UUID> transferts);
}
