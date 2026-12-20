package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.AbonnementAlerteJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Cibles des abonnements aux alertes du tenant (VF-50). */
public interface AbonnementsAlertesDepot extends Repository<AbonnementAlerteJpa, AbonnementAlerteJpa.Cle> {

    List<AbonnementAlerteJpa> findByLocataireIdAndAbonneNatureAndAbonne(UUID locataireId, String abonneNature, String abonne);

    /** Cibles du tenant, par abonné, au plus {@code limite}. */
    @Query(value = "SELECT * FROM pilotage.abonnement_alerte WHERE locataire_id = :locataire "
            + "ORDER BY abonne_nature, abonne, type, site_id NULLS FIRST LIMIT :limite", nativeQuery = true)
    List<AbonnementAlerteJpa> tous(@Param("locataire") UUID locataire, @Param("limite") int limite);
}
