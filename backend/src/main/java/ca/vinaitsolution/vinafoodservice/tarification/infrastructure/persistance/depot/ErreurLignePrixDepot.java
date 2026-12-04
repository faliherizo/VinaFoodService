package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ErreurLignePrixJpa;
import org.springframework.data.repository.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Erreurs des lignes d'une liste de prix, par ligne puis par rang (ADR 0009). */
public interface ErreurLignePrixDepot extends Repository<ErreurLignePrixJpa, ErreurLignePrixJpa.Cle> {

    List<ErreurLignePrixJpa> findByLocataireIdAndListeIdOrderByNumeroAscRangAsc(UUID locataireId, UUID listeId);

    List<ErreurLignePrixJpa> findByLocataireIdAndListeIdAndNumeroInOrderByNumeroAscRangAsc(UUID locataireId, UUID listeId,
                                                                                          Collection<Integer> numeros);
}
