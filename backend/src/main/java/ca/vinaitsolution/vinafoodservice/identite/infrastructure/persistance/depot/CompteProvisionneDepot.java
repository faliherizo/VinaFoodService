package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.application.critere.CriteresScim;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurProvisionneVue;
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

    @Query("""
            select new ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurProvisionneVue(
              c.utilisateurId, c.nomUtilisateur, u.nomAffiche, c.identifiantExterne, u.estActif)
            from CompteProvisionneJpa c join UtilisateurJpa u on u.locataireId = c.locataireId and u.id = c.utilisateurId
            where c.locataireId = :locataire and c.utilisateurId = :utilisateur""")
    Optional<UtilisateurProvisionneVue> vue(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);

    /** Tri sur {@code lower(nomUtilisateur)}, que sert l'index d'unicité du nom. */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurProvisionneVue(
              c.utilisateurId, c.nomUtilisateur, u.nomAffiche, c.identifiantExterne, u.estActif)
            from CompteProvisionneJpa c join UtilisateurJpa u on u.locataireId = c.locataireId and u.id = c.utilisateurId
            where c.locataireId = :locataire and (cast(:nom as String) is null or lower(c.nomUtilisateur) = lower(cast(:nom as String)))
              and (cast(:externe as String) is null or c.identifiantExterne = cast(:externe as String))
            order by lower(c.nomUtilisateur), c.utilisateurId limit :#{#criteres.nombre()} offset :#{#criteres.decalage()}""")
    List<UtilisateurProvisionneVue> tranche(@Param("locataire") UUID locataire, @Param("nom") String nom, @Param("externe") String externe,
                                            @Param("criteres") CriteresScim criteres);

    @Query("""
            select count(*) from CompteProvisionneJpa c join UtilisateurJpa u on u.locataireId = c.locataireId and u.id = c.utilisateurId
            where c.locataireId = :locataire and (cast(:nom as String) is null or lower(c.nomUtilisateur) = lower(cast(:nom as String)))
              and (cast(:externe as String) is null or c.identifiantExterne = cast(:externe as String))""")
    long nombre(@Param("locataire") UUID locataire, @Param("nom") String nom, @Param("externe") String externe);
}
