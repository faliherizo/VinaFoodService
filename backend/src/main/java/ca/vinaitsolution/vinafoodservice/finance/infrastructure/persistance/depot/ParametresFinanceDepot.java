package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.ParametresFinanceJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Paramètres financiers du tenant (ADR 0009). */
public interface ParametresFinanceDepot extends Repository<ParametresFinanceJpa, UUID> {

    Optional<ParametresFinanceJpa> findByLocataireId(UUID locataireId);
}
