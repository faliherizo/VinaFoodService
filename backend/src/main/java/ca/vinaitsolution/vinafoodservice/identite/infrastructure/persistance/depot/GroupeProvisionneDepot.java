package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.GroupeProvisionneJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Groupes provisionnés (ADR 0111) et leurs tables de liaison, écrites ligne à ligne par requêtes natives : les liaisons n'ont pas
 * d'entité, pour qu'un ajout à un groupe de 10 000 membres n'en charge aucun.
 */
public interface GroupeProvisionneDepot extends JpaRepository<GroupeProvisionneJpa, UUID> {

    Optional<GroupeProvisionneJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM GroupeProvisionneJpa g WHERE g.locataireId = :locataire AND g.id = :id")
    int retirer(@Param("locataire") UUID locataire, @Param("id") UUID id);

    @Query(value = "SELECT utilisateur_id FROM identite.membre_groupe_provisionne WHERE locataire_id = :locataire "
            + "AND groupe_id = :groupe ORDER BY utilisateur_id", nativeQuery = true)
    List<UUID> membres(@Param("locataire") UUID locataire, @Param("groupe") UUID groupe);

    @Modifying
    @Query(value = "INSERT INTO identite.membre_groupe_provisionne (locataire_id, groupe_id, utilisateur_id) "
            + "VALUES (:locataire, :groupe, :cible) ON CONFLICT DO NOTHING", nativeQuery = true)
    int ajouterMembre(@Param("locataire") UUID locataire, @Param("groupe") UUID groupe, @Param("cible") UUID cible);

    @Modifying
    @Query(value = "DELETE FROM identite.membre_groupe_provisionne WHERE locataire_id = :locataire AND groupe_id = :groupe "
            + "AND utilisateur_id = :cible", nativeQuery = true)
    int retirerMembre(@Param("locataire") UUID locataire, @Param("groupe") UUID groupe, @Param("cible") UUID cible);

    @Modifying
    @Query(value = "DELETE FROM identite.membre_groupe_provisionne WHERE locataire_id = :locataire AND utilisateur_id = :utilisateur",
            nativeQuery = true)
    int retirerDesGroupes(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);

    @Query(value = "SELECT role_id FROM identite.role_groupe_provisionne WHERE locataire_id = :locataire AND groupe_id = :groupe "
            + "ORDER BY role_id", nativeQuery = true)
    List<UUID> roles(@Param("locataire") UUID locataire, @Param("groupe") UUID groupe);

    @Modifying
    @Query(value = "INSERT INTO identite.role_groupe_provisionne (locataire_id, groupe_id, role_id) "
            + "VALUES (:locataire, :groupe, :cible) ON CONFLICT DO NOTHING", nativeQuery = true)
    int lierRole(@Param("locataire") UUID locataire, @Param("groupe") UUID groupe, @Param("cible") UUID cible);

    @Modifying
    @Query(value = "DELETE FROM identite.role_groupe_provisionne WHERE locataire_id = :locataire AND groupe_id = :groupe "
            + "AND role_id = :cible", nativeQuery = true)
    int delierRole(@Param("locataire") UUID locataire, @Param("groupe") UUID groupe, @Param("cible") UUID cible);

    @Query(value = "SELECT DISTINCT r.role_id FROM identite.role_groupe_provisionne r JOIN identite.membre_groupe_provisionne m "
            + "ON m.locataire_id = r.locataire_id AND m.groupe_id = r.groupe_id "
            + "WHERE m.locataire_id = :locataire AND m.utilisateur_id = :utilisateur", nativeQuery = true)
    List<UUID> rolesDuMembre(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);
}
