package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.RecetteJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Recettes du tenant : requêtes dérivées sur la clé complète (ADR 0009). */
public interface RecetteDepot extends Repository<RecetteJpa, RecetteJpa.Cle> {

    Optional<RecetteJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    boolean existsByLocataireIdAndId(UUID locataireId, UUID id);
}
