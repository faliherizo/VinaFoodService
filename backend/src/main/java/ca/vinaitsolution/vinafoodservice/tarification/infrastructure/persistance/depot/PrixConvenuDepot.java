package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.PrixConvenuJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Prix convenus d'un contrat, dans l'ordre de leur ajout (ADR 0009) ; au plus 500 par contrat. */
public interface PrixConvenuDepot extends Repository<PrixConvenuJpa, PrixConvenuJpa.Cle> {

    List<PrixConvenuJpa> findByLocataireIdAndContratIdOrderByRang(UUID locataireId, UUID contratId);
}
