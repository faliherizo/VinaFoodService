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

    @Query(value = "SELECT role_id FROM identite.attribution WHERE locataire_id = :locataire AND utilisateur_id = :utilisateur "
            + "AND source = 'federation'", nativeQuery = true)
    List<UUID> roles(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);

    @Modifying
    @Query(value = "DELETE FROM identite.attribution WHERE locataire_id = :locataire AND utilisateur_id = :utilisateur "
            + "AND role_id = :role AND source = 'federation'", nativeQuery = true)
    int retirer(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur, @Param("role") UUID role);

    /** Pour tout le tenant ; sans effet si le rôle est déjà attribué (à la main, par l'annuaire ou par la fédération). */
    @Modifying
    @Query(value = "INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id, source) "
            + "VALUES (:locataire, :id, :utilisateur, :role, 'federation') ON CONFLICT DO NOTHING", nativeQuery = true)
    int ajouter(@Param("locataire") UUID locataire, @Param("id") UUID id, @Param("utilisateur") UUID utilisateur,
                @Param("role") UUID role);
}
