package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.CompteProvisionneJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Comptes provisionnés (ADR 0111) ; toujours dans la portée du tenant (RLS forcée), le tenant figurant aussi au filtre. */
public interface CompteProvisionneDepot extends JpaRepository<CompteProvisionneJpa, UUID> {

    Optional<CompteProvisionneJpa> findByLocataireIdAndUtilisateurId(UUID locataireId, UUID utilisateurId);

    @Query("SELECT c.utilisateurId FROM CompteProvisionneJpa c WHERE c.locataireId = :locataire AND c.utilisateurId IN :utilisateurs")
    List<UUID> provisionnesParmi(@Param("locataire") UUID locataire, @Param("utilisateurs") Collection<UUID> utilisateurs);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM CompteProvisionneJpa c WHERE c.locataireId = :locataire AND c.utilisateurId = :utilisateur")
    int retirer(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);
}
