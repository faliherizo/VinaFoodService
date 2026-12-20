package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.jpa.RoleProfilTableauJpa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/** Rattachements des rôles aux profils du tableau de bord. */
public interface RoleProfilTableauDepot extends JpaRepository<RoleProfilTableauJpa, RoleProfilTableauJpa.Cle> {

    List<RoleProfilTableauJpa> findByLocataireId(UUID locataireId);

    List<RoleProfilTableauJpa> findByLocataireIdAndProfilId(UUID locataireId, UUID profilId);
}
