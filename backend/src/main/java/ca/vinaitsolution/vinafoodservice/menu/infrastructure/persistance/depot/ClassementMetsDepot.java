package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.ClassementMetsJpa;
import org.springframework.data.repository.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Classements des mets du tenant, filtrés explicitement par tenant (ADR 0009) ; l'écriture conditionnelle est dans l'adaptateur. */
public interface ClassementMetsDepot extends Repository<ClassementMetsJpa, ClassementMetsJpa.Cle> {

    Optional<ClassementMetsJpa> findByLocataireIdAndRecetteId(UUID locataireId, UUID recetteId);

    /** Au plus les mets demandés (≤ 500). */
    List<ClassementMetsJpa> findByLocataireIdAndRecetteIdIn(UUID locataireId, Collection<UUID> recettes);
}
