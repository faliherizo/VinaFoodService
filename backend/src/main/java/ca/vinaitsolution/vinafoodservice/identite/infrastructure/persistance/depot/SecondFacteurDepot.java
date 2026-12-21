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
    @Modifying(flushAutomatically = true)
    @Query("delete from SecondFacteurJpa f where f.locataireId = :locataire and f.utilisateurId = :utilisateur")
    int supprimer(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);

    @Modifying(flushAutomatically = true)
    @Query("delete from CodeSecoursJpa c where c.locataireId = :locataire and c.utilisateurId = :utilisateur")
    int supprimerCodes(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);

    @Modifying(flushAutomatically = true)
    @Query("insert into CodeSecoursJpa (locataireId, empreinte, utilisateurId) values (:locataire, :empreinte, :utilisateur)")
    int insererCode(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur, @Param("empreinte") String empreinte);

    /** Consomme le code : suppression dont une seule exécution concurrente réussit, le nombre de lignes tranche. */
    @Modifying(flushAutomatically = true)
    @Query("delete from CodeSecoursJpa c where c.locataireId = :locataire and c.utilisateurId = :utilisateur and c.empreinte = :empreinte")
    int consommerCode(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur, @Param("empreinte") String empreinte);

    @Query("select count(*) from CodeSecoursJpa c where c.locataireId = :locataire and c.utilisateurId = :utilisateur")
    long compterCodes(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);
}
