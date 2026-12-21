package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement.MembreRoleEnregistrement;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement.RoleSujetEnregistrement;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.AttributionJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttributionDepot extends JpaRepository<AttributionJpa, UUID> {

    Optional<AttributionJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    List<AttributionJpa> findFirst200ByLocataireIdAndUtilisateurId(UUID locataireId, UUID utilisateurId);

    /** Nom de chaque rôle attribué à ces sujets, quelle que soit la portée ; un rôle attribué deux fois n'est rendu qu'une fois (EF-62). */
    @Query("""
            select distinct new ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement.RoleSujetEnregistrement(
              u.sujet, r.nom)
            from UtilisateurJpa u join AttributionJpa a on a.locataireId = u.locataireId and a.utilisateurId = u.id
            join RoleJpa r on r.locataireId = a.locataireId and r.id = a.roleId
            where u.locataireId = :locataire and u.sujet in :sujets order by u.sujet, r.nom""")
    List<RoleSujetEnregistrement> rolesDesSujets(@Param("locataire") UUID locataire, @Param("sujets") Collection<String> sujets);

    /** Sujets des comptes actifs de ces rôles (VF-50). */
    @Query("""
            select distinct new ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement.MembreRoleEnregistrement(
              a.roleId, u.sujet)
            from AttributionJpa a join UtilisateurJpa u on u.locataireId = a.locataireId and u.id = a.utilisateurId
            where a.locataireId = :locataire and u.estActif and a.roleId in :roles order by a.roleId, u.sujet""")
    List<MembreRoleEnregistrement> membres(@Param("locataire") UUID locataire, @Param("roles") Collection<UUID> roles, Limit limite);

    @Query("""
            select distinct a.roleId from AttributionJpa a join UtilisateurJpa u on u.locataireId = a.locataireId and u.id = a.utilisateurId
            where a.locataireId = :locataire and u.estActif and u.sujet = :sujet""")
    List<UUID> rolesDuSujet(@Param("locataire") UUID locataire, @Param("sujet") String sujet);
}
