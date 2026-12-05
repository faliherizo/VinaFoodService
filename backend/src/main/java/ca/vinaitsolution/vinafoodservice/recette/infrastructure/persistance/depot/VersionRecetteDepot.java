package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.VersionRecetteJpa;
import org.springframework.data.repository.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Versions des recettes du tenant, filtrées explicitement par tenant (ADR 0009). */
public interface VersionRecetteDepot extends Repository<VersionRecetteJpa, VersionRecetteJpa.Cle> {

    /** Au plus 99 versions par recette (ADR 0113). */
    List<VersionRecetteJpa> findByLocataireIdAndRecetteIdOrderByNumero(UUID locataireId, UUID recetteId);

    /** Versions des recettes d'une page (au plus 100 recettes de 99 versions). */
    List<VersionRecetteJpa> findByLocataireIdAndRecetteIdIn(UUID locataireId, Collection<UUID> recettes);

    /** Versions dans un état des recettes d'une page (au plus 100 recettes ; une seule version active par recette). */
    List<VersionRecetteJpa> findByLocataireIdAndRecetteIdInAndEtat(UUID locataireId, Collection<UUID> recettes, String etat);

    Optional<VersionRecetteJpa> findByLocataireIdAndRecetteIdAndNumero(UUID locataireId, UUID recetteId, int numero);
}
