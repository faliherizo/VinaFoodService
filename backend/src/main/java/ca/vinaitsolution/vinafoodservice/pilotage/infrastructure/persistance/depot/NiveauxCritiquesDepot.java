package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.NiveauCritiqueJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Niveaux critiques des denrées du tenant (au plus 500, borne du domaine). */
public interface NiveauxCritiquesDepot extends Repository<NiveauCritiqueJpa, NiveauCritiqueJpa.Cle> {

    List<NiveauCritiqueJpa> findByLocataireIdOrderByDenreeIdAscSiteIdAsc(UUID locataireId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from NiveauCritiqueJpa l where l.locataireId = :locataire")
    void effacer(@Param("locataire") UUID locataire);
}
