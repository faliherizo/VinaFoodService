package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.ParametresNutritionJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de nutrition du tenant (ADR 0009) ; l'écriture conditionnelle est dans l'adaptateur (ADR 0040). */
public interface ParametresNutritionDepot extends Repository<ParametresNutritionJpa, UUID> {

    Optional<ParametresNutritionJpa> findByLocataireId(UUID locataireId);
}
