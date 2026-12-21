package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.AttributionJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/**
 * Attributions de source {@code federation} (ADR 0111), sur l'entité {@link AttributionJpa} de {@code identite.attribution} : les
 * attributions manuelles et d'annuaire ne sont jamais lues ni touchées ici.
 */
public interface AttributionFederationDepot extends Repository<AttributionJpa, UUID> {

    @Query("select a.roleId from AttributionJpa a where a.locataireId = :locataire and a.utilisateurId = :utilisateur and a.source = 'federation'")
    List<UUID> roles(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);

    @Modifying(flushAutomatically = true)
    @Query("""
            delete from AttributionJpa a where a.locataireId = :locataire and a.utilisateurId = :utilisateur and a.roleId = :role
              and a.source = 'federation'""")
    int retirer(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur, @Param("role") UUID role);

    /** Pour tout le tenant ; sans effet si le rôle est déjà attribué (à la main, par l'annuaire ou par la fédération). */
    @Modifying(flushAutomatically = true)
    @Query("""
            insert into AttributionJpa (locataireId, id, utilisateurId, roleId, source)
            values (:locataire, :id, :utilisateur, :role, 'federation') on conflict do nothing""")
    int ajouter(@Param("locataire") UUID locataire, @Param("id") UUID id, @Param("utilisateur") UUID utilisateur,
                @Param("role") UUID role);
}
