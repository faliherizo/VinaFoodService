package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.LignePrixJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Lignes d'une liste de prix, par numéro (ADR 0009) ; une liste en compte au plus 5 000. */
public interface LignePrixDepot extends Repository<LignePrixJpa, LignePrixJpa.Cle> {

    List<LignePrixJpa> findByLocataireIdAndListeIdOrderByNumero(UUID locataireId, UUID listeId);
}
