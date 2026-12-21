package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.ArticleProposeJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Proposition d'une demande (au plus 30 articles, contrainte de la base), dans l'ordre. */
public interface ArticleProposeDepot extends Repository<ArticleProposeJpa, ArticleProposeJpa.Cle> {

    List<ArticleProposeJpa> findFirst30ByLocataireIdAndDemandeIdOrderByRangAsc(UUID locataireId, UUID demandeId);
}
