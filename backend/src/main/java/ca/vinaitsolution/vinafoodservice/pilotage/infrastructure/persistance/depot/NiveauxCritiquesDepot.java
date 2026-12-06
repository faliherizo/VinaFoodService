package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.NiveauCritiqueJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Niveaux critiques des denrées du tenant (au plus 500, borne du domaine). */
public interface NiveauxCritiquesDepot extends Repository<NiveauCritiqueJpa, NiveauCritiqueJpa.Cle> {

    List<NiveauCritiqueJpa> findByLocataireIdOrderByDenreeIdAscSiteIdAsc(UUID locataireId);
}
