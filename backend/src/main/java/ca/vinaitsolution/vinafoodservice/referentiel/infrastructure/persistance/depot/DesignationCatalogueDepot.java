package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.DesignationCatalogueJpa;
import org.springframework.data.jpa.repository.JpaRepository;

/** Clé (tenant, rôle) : un {@code findById} ne lit que la ligne du tenant demandé ; la RLS reste le second rideau. */
public interface DesignationCatalogueDepot extends JpaRepository<DesignationCatalogueJpa, DesignationCatalogueJpa.Cle> {
}
