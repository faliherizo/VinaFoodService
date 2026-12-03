package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.ParametresConnexionLocaleJpa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ParametresConnexionLocaleDepot extends JpaRepository<ParametresConnexionLocaleJpa, UUID> {
}
