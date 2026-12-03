package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.SecondFacteurJpa;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Seconds facteurs du tenant et leurs codes de secours (ADR 0045). */
public interface SecondFacteurDepot extends Repository<SecondFacteurJpa, UUID> {

    Optional<SecondFacteurJpa> findByLocataireIdAndUtilisateurId(UUID locataireId, UUID utilisateurId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SecondFacteurJpa> findVerrouilleByLocataireIdAndUtilisateurId(UUID locataireId, UUID utilisateurId);

    /** Supprime le second facteur ; ses codes de secours suivent (ON DELETE CASCADE). */
    @Modifying
    @Query(value = "DELETE FROM identite.second_facteur WHERE locataire_id = :locataire AND utilisateur_id = :utilisateur",
            nativeQuery = true)
    int supprimer(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);

    @Modifying
    @Query(value = "DELETE FROM identite.code_secours WHERE locataire_id = :locataire AND utilisateur_id = :utilisateur",
            nativeQuery = true)
    int supprimerCodes(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);

    @Modifying
    @Query(value = "INSERT INTO identite.code_secours (locataire_id, empreinte, utilisateur_id) VALUES (:locataire, :empreinte, "
            + ":utilisateur)", nativeQuery = true)
    int insererCode(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur, @Param("empreinte") String empreinte);

    /** Consomme le code : DELETE dont une seule exécution concurrente réussit. */
    @Modifying
    @Query(value = "DELETE FROM identite.code_secours WHERE locataire_id = :locataire AND utilisateur_id = :utilisateur "
            + "AND empreinte = :empreinte", nativeQuery = true)
    int consommerCode(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur, @Param("empreinte") String empreinte);

    @Query(value = "SELECT count(*) FROM identite.code_secours WHERE locataire_id = :locataire AND utilisateur_id = :utilisateur",
            nativeQuery = true)
    long compterCodes(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);
}
