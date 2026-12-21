package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.AttributionJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Attributions de source {@code annuaire} (EF-31) : les attributions manuelles ne sont jamais lues ni touchées ici. */
public interface AttributionAnnuaireDepot extends Repository<AttributionJpa, UUID> {

    @Query("select a.roleId from AttributionJpa a where a.locataireId = :locataire and a.utilisateurId = :utilisateur and a.source = 'annuaire'")
    List<UUID> roles(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);

    @Modifying(flushAutomatically = true)
    @Query("""
            delete from AttributionJpa a where a.locataireId = :locataire and a.utilisateurId = :utilisateur and a.roleId = :role
              and a.source = 'annuaire'""")
    int retirer(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur, @Param("role") UUID role);

    /** Ajoute le rôle pour tout le tenant ; sans effet s'il est déjà attribué (manuellement ou par l'annuaire). */
    @Modifying(flushAutomatically = true)
    @Query("""
            insert into AttributionJpa (locataireId, id, utilisateurId, roleId, source)
            values (:locataire, :id, :utilisateur, :role, 'annuaire') on conflict do nothing""")
    int ajouter(@Param("locataire") UUID locataire, @Param("id") UUID id, @Param("utilisateur") UUID utilisateur,
                @Param("role") UUID role);
}
