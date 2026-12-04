package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.AppartenanceOrganisationJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Appartenance des utilisateurs du tenant aux organisations partenaires (VF-01c). */
public interface AppartenanceOrganisationDepot extends Repository<AppartenanceOrganisationJpa, UUID> {

    @Modifying
    @Query(value = "INSERT INTO identite.appartenance_organisation (locataire_id, utilisateur_id, partenaire_id) "
            + "VALUES (:locataire, :utilisateur, :partenaire) ON CONFLICT (locataire_id, utilisateur_id) "
            + "DO UPDATE SET partenaire_id = EXCLUDED.partenaire_id, modifie_le = now()", nativeQuery = true)
    int enregistrer(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur, @Param("partenaire") UUID partenaire);

    @Modifying
    @Query(value = "DELETE FROM identite.appartenance_organisation WHERE locataire_id = :locataire AND utilisateur_id = :utilisateur",
            nativeQuery = true)
    int supprimer(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);

    Optional<AppartenanceOrganisationJpa> findByLocataireIdAndUtilisateurId(UUID locataireId, UUID utilisateurId);

    @Query(value = "SELECT a.partenaire_id FROM identite.appartenance_organisation a JOIN identite.utilisateur u "
            + "ON u.locataire_id = a.locataire_id AND u.id = a.utilisateur_id "
            + "WHERE a.locataire_id = :locataire AND u.sujet = :sujet", nativeQuery = true)
    Optional<UUID> partenaireDuSujet(@Param("locataire") UUID locataire, @Param("sujet") String sujet);
}
