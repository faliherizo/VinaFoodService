package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.application.critere.CriteresScim;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement.GroupeDenombreEnregistrement;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement.LiaisonGroupeEnregistrement;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.GroupeProvisionneJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Groupes provisionnés (ADR 0111) et leurs liaisons aux membres et aux rôles, écrites ligne à ligne et lues par identifiants : un ajout
 * à un groupe de 10 000 membres n'en charge aucun.
 */
public interface GroupeProvisionneDepot extends JpaRepository<GroupeProvisionneJpa, UUID> {

    Optional<GroupeProvisionneJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM GroupeProvisionneJpa g WHERE g.locataireId = :locataire AND g.id = :id")
    int retirer(@Param("locataire") UUID locataire, @Param("id") UUID id);

    /** Filtre absent : paramètre nul, dont la conversion donne le type que la base ne peut pas déduire. */
    @Query("""
            select g from GroupeProvisionneJpa g where g.locataireId = :locataire
              and (cast(:nom as String) is null or lower(g.nom) = lower(cast(:nom as String)))
              and (cast(:externe as String) is null or g.identifiantExterne = cast(:externe as String))
            order by lower(g.nom), g.id limit :#{#criteres.nombre()} offset :#{#criteres.decalage()}""")
    List<GroupeProvisionneJpa> tranche(@Param("locataire") UUID locataire, @Param("nom") String nom, @Param("externe") String externe,
                                       @Param("criteres") CriteresScim criteres);

    @Query("""
            select count(*) from GroupeProvisionneJpa g where g.locataireId = :locataire
              and (cast(:nom as String) is null or lower(g.nom) = lower(cast(:nom as String)))
              and (cast(:externe as String) is null or g.identifiantExterne = cast(:externe as String))""")
    long nombre(@Param("locataire") UUID locataire, @Param("nom") String nom, @Param("externe") String externe);

    /** Groupes du tenant, leur nombre de membres compté par la base : aucun membre n'est lu. */
    @Query(value = """
            select new ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement.GroupeDenombreEnregistrement(
              g.id, g.nom, (select count(*) from MembreGroupeProvisionneJpa m where m.locataireId = g.locataireId and m.groupeId = g.id))
            from GroupeProvisionneJpa g where g.locataireId = :locataire order by lower(g.nom), g.id""",
            countQuery = "select count(*) from GroupeProvisionneJpa g where g.locataireId = :locataire")
    Page<GroupeDenombreEnregistrement> denombres(@Param("locataire") UUID locataire, Pageable page);

    @Query("""
            select m.utilisateurId from MembreGroupeProvisionneJpa m where m.locataireId = :locataire and m.groupeId = :groupe
            order by m.utilisateurId""")
    List<UUID> membres(@Param("locataire") UUID locataire, @Param("groupe") UUID groupe);

    @Query("""
            select new ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement.LiaisonGroupeEnregistrement(
              m.groupeId, m.utilisateurId)
            from MembreGroupeProvisionneJpa m where m.locataireId = :locataire and m.groupeId in :groupes
            order by m.groupeId, m.utilisateurId""")
    List<LiaisonGroupeEnregistrement> membresDes(@Param("locataire") UUID locataire, @Param("groupes") Collection<UUID> groupes);

    @Modifying(flushAutomatically = true)
    @Query("""
            insert into MembreGroupeProvisionneJpa (locataireId, groupeId, utilisateurId) values (:locataire, :groupe, :cible)
            on conflict (locataireId, groupeId, utilisateurId) do nothing""")
    int ajouterMembre(@Param("locataire") UUID locataire, @Param("groupe") UUID groupe, @Param("cible") UUID cible);

    @Modifying(flushAutomatically = true)
    @Query("""
            delete from MembreGroupeProvisionneJpa m where m.locataireId = :locataire and m.groupeId = :groupe
              and m.utilisateurId = :cible""")
    int retirerMembre(@Param("locataire") UUID locataire, @Param("groupe") UUID groupe, @Param("cible") UUID cible);

    @Modifying(flushAutomatically = true)
    @Query("delete from MembreGroupeProvisionneJpa m where m.locataireId = :locataire and m.utilisateurId = :utilisateur")
    int retirerDesGroupes(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);

    @Query("select r.roleId from RoleGroupeProvisionneJpa r where r.locataireId = :locataire and r.groupeId = :groupe order by r.roleId")
    List<UUID> roles(@Param("locataire") UUID locataire, @Param("groupe") UUID groupe);

    @Query("""
            select new ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement.LiaisonGroupeEnregistrement(
              r.groupeId, r.roleId)
            from RoleGroupeProvisionneJpa r where r.locataireId = :locataire and r.groupeId in :groupes order by r.groupeId, r.roleId""")
    List<LiaisonGroupeEnregistrement> rolesDes(@Param("locataire") UUID locataire, @Param("groupes") Collection<UUID> groupes);

    @Modifying(flushAutomatically = true)
    @Query("""
            insert into RoleGroupeProvisionneJpa (locataireId, groupeId, roleId) values (:locataire, :groupe, :cible)
            on conflict (locataireId, groupeId, roleId) do nothing""")
    int lierRole(@Param("locataire") UUID locataire, @Param("groupe") UUID groupe, @Param("cible") UUID cible);

    @Modifying(flushAutomatically = true)
    @Query("delete from RoleGroupeProvisionneJpa r where r.locataireId = :locataire and r.groupeId = :groupe and r.roleId = :cible")
    int delierRole(@Param("locataire") UUID locataire, @Param("groupe") UUID groupe, @Param("cible") UUID cible);

    @Query("""
            select distinct r.roleId from RoleGroupeProvisionneJpa r
            join MembreGroupeProvisionneJpa m on m.locataireId = r.locataireId and m.groupeId = r.groupeId
            where m.locataireId = :locataire and m.utilisateurId = :utilisateur""")
    List<UUID> rolesDuMembre(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);
}
