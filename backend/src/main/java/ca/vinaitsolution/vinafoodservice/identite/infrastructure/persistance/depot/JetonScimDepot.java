package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.JetonScimJpa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JetonScimDepot extends JpaRepository<JetonScimJpa, UUID> {
}
