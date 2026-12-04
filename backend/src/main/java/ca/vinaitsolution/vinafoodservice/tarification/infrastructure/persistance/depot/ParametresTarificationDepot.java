package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ParametresTarificationJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de tarification du tenant (ADR 0009) ; l'écriture conditionnelle est dans l'adaptateur (ADR 0040). */
public interface ParametresTarificationDepot extends Repository<ParametresTarificationJpa, UUID> {

    Optional<ParametresTarificationJpa> findByLocataireId(UUID locataireId);
}
