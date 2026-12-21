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

    /** Insère ou remplace l'organisation de la personne en une instruction : deux premières désignations simultanées ne se heurtent pas. */
    @Modifying(flushAutomatically = true)
    @Query("""
            insert into AppartenanceOrganisationJpa (locataireId, utilisateurId, partenaireId) values (:locataire, :utilisateur, :partenaire)
            on conflict (locataireId, utilisateurId) do update set partenaireId = excluded.partenaireId, modifieLe = instant""")
    int enregistrer(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur, @Param("partenaire") UUID partenaire);

    @Modifying(flushAutomatically = true)
    @Query("delete from AppartenanceOrganisationJpa a where a.locataireId = :locataire and a.utilisateurId = :utilisateur")
    int supprimer(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);

    Optional<AppartenanceOrganisationJpa> findByLocataireIdAndUtilisateurId(UUID locataireId, UUID utilisateurId);

    @Query("""
            select a.partenaireId from AppartenanceOrganisationJpa a
            join UtilisateurJpa u on u.locataireId = a.locataireId and u.id = a.utilisateurId
            where a.locataireId = :locataire and u.sujet = :sujet""")
    Optional<UUID> partenaireDuSujet(@Param("locataire") UUID locataire, @Param("sujet") String sujet);
}
