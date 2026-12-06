package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.ParametresInventaireJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de l'inventaire du tenant (ADR 0009) ; l'écriture conditionnelle est dans l'adaptateur. */
public interface ParametresInventaireDepot extends Repository<ParametresInventaireJpa, UUID> {

    Optional<ParametresInventaireJpa> findByLocataireId(UUID locataireId);
}
