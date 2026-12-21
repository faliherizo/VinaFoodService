package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.PersonneHabiliteeVue;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement.CourrielSujetEnregistrement;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.UtilisateurJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UtilisateurDepot extends JpaRepository<UtilisateurJpa, UUID> {

    Optional<UtilisateurJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    Optional<UtilisateurJpa> findByLocataireIdAndSujet(UUID locataireId, String sujet);

    Page<UtilisateurJpa> findByLocataireIdOrderBySujet(UUID locataireId, Pageable page);

    long countByLocataireIdAndEstActifTrue(UUID locataireId);

    /** Comptes actifs détenant la permission par un rôle attribué, toutes portées et toutes sources confondues (VM-09). */
    @Query(value = """
            select new ca.vinaitsolution.vinafoodservice.commun.application.vue.PersonneHabiliteeVue(u.id, u.sujet, u.nomAffiche)
            from UtilisateurJpa u where u.locataireId = :locataire and u.estActif
              and exists (select 1 from AttributionJpa a join RoleJpa r on r.locataireId = a.locataireId and r.id = a.roleId
                          join r.permissions p where a.locataireId = u.locataireId and a.utilisateurId = u.id
                            and p.locataireId = r.locataireId and p.permission = :permission)
            order by u.nomAffiche, u.id""", countQuery = """
            select count(*) from UtilisateurJpa u where u.locataireId = :locataire and u.estActif
              and exists (select 1 from AttributionJpa a join RoleJpa r on r.locataireId = a.locataireId and r.id = a.roleId
                          join r.permissions p where a.locataireId = u.locataireId and a.utilisateurId = u.id
                            and p.locataireId = r.locataireId and p.permission = :permission)""")
    Page<PersonneHabiliteeVue> habilites(@Param("locataire") UUID locataire, @Param("permission") String permission, Pageable page);

    @Query("""
            select new ca.vinaitsolution.vinafoodservice.commun.application.vue.PersonneHabiliteeVue(u.id, u.sujet, u.nomAffiche)
            from UtilisateurJpa u where u.locataireId = :locataire and u.estActif and u.id = :id
              and exists (select 1 from AttributionJpa a join RoleJpa r on r.locataireId = a.locataireId and r.id = a.roleId
                          join r.permissions p where a.locataireId = u.locataireId and a.utilisateurId = u.id
                            and p.locataireId = r.locataireId and p.permission = :permission)""")
    Optional<PersonneHabiliteeVue> habilite(@Param("locataire") UUID locataire, @Param("permission") String permission, @Param("id") UUID id);

    /** Adresse du compte local, la seule que l'identité conserve ; comptes actifs seulement. */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement.CourrielSujetEnregistrement(
              u.sujet, c.courriel)
            from UtilisateurJpa u join CompteLocalJpa c on c.locataireId = u.locataireId and c.utilisateurId = u.id
            where u.locataireId = :locataire and u.estActif and u.sujet in :sujets""")
    List<CourrielSujetEnregistrement> courriels(@Param("locataire") UUID locataire, @Param("sujets") Collection<String> sujets);
}
