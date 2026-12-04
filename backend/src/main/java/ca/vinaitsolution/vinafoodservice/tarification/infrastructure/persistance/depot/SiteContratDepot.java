package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.SiteContratJpa;
import org.springframework.data.repository.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Sites desservis par des contrats du tenant (ADR 0009). */
public interface SiteContratDepot extends Repository<SiteContratJpa, SiteContratJpa.Cle> {

    List<SiteContratJpa> findByLocataireIdAndContratIdInOrderBySiteId(UUID locataireId, Collection<UUID> contratIds);
}
