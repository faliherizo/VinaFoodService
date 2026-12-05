package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.PhotoRecetteJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Lectures de {@code recette.photo}. */
public interface PhotoRecetteDepot extends Repository<PhotoRecetteJpa, PhotoRecetteJpa.Cle> {

    /** Au plus 10 lignes par recette (album borné). */
    List<PhotoRecetteJpa> findByLocataireIdAndRecetteIdOrderByRang(UUID locataireId, UUID recetteId);

    Optional<PhotoRecetteJpa> findByLocataireIdAndRecetteIdAndId(UUID locataireId, UUID recetteId, UUID id);
}
