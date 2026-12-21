package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.LienReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.LienReinitialisationJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface LienReinitialisationDepot extends JpaRepository<LienReinitialisationJpa, UUID> {

    Optional<LienReinitialisationJpa> findByLocataireIdAndEmpreinte(UUID locataireId, String empreinte);

    Optional<LienReinitialisationJpa> findByLocataireIdAndUtilisateurId(UUID locataireId, UUID utilisateurId);

    /** Une seule suppression réussit, même en concurrence : le nombre de lignes tranche (usage unique). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM LienReinitialisationJpa l WHERE l.locataireId = :locataire AND l.empreinte = :empreinte")
    int consommer(UUID locataire, String empreinte);

    /** Un seul lien en cours par compte, même pour deux demandes simultanées : l'insertion remplace l'existant sans conflit. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into LienReinitialisationJpa (locataireId, utilisateurId, empreinte, emisLe, expireLe)
            values (:#{#lien.locataire().valeur()}, :#{#lien.utilisateur().valeur()}, :#{#lien.empreinte()}, :#{#lien.emisLe()},
              :#{#lien.expireLe()})
            on conflict (locataireId, utilisateurId) do update set empreinte = excluded.empreinte, emisLe = excluded.emisLe,
              expireLe = excluded.expireLe""")
    void remplacer(@Param("lien") LienReinitialisation lien);

    /** Liens échus du tenant, purgés à chaque émission (aucune empreinte inutile conservée). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM LienReinitialisationJpa l WHERE l.locataireId = :locataire AND l.expireLe <= :maintenant")
    void purgerEchus(UUID locataire, Instant maintenant);
}
