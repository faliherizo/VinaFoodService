package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.AbonnementAlerteJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Cibles des abonnements aux alertes du tenant (VF-50). */
public interface AbonnementsAlertesDepot extends Repository<AbonnementAlerteJpa, AbonnementAlerteJpa.Cle> {

    List<AbonnementAlerteJpa> findByLocataireIdAndAbonneNatureAndAbonne(UUID locataireId, String abonneNature, String abonne);

    /** Cibles du tenant, par abonné. */
    @Query("""
            select a from AbonnementAlerteJpa a where a.locataireId = :locataire
            order by a.abonneNature, a.abonne, a.type, a.siteId nulls first""")
    List<AbonnementAlerteJpa> tous(@Param("locataire") UUID locataire, Limit limite);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from AbonnementAlerteJpa a where a.locataireId = :locataire and a.abonneNature = :nature and a.abonne = :abonne")
    void effacer(@Param("locataire") UUID locataire, @Param("nature") String nature, @Param("abonne") String abonne);
}
