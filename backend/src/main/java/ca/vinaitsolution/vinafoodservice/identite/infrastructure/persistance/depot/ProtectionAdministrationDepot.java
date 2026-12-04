package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.ProtectionAdministrationJpa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProtectionAdministrationDepot extends JpaRepository<ProtectionAdministrationJpa, UUID> {
}
