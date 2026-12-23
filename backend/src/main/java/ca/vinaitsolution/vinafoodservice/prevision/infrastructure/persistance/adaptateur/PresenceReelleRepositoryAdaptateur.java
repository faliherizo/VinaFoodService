package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.PresenceReelleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot.PresenceReelleDepot;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.mappeur.PresencesFacteursPersistanceMappeur;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Présences réelles du tenant (ADR 0009) : une par repas, corrigée sur place par une écriture unique, dans la portée du tenant. */
@Repository
public class PresenceReelleRepositoryAdaptateur implements PresenceReelleRepository {

    private final PresenceReelleDepot depot;
    private final PorteeLocataire portee;

    public PresenceReelleRepositoryAdaptateur(PresenceReelleDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PresenceReelle> duRepas(LocataireId locataire, PresenceReelle.Repas repas) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndSiteIdAndJourAndTypeRepasId(locataire.valeur(), repas.site().valeur(), repas.jour(),
                repas.type().valeur()).map(PresencesFacteursPersistanceMappeur::presence);
    }

    @Override
    @Transactional
    public void enregistrer(PresenceReelle presence) {
        portee.appliquer(presence.locataire());
        depot.enregistrer(PresencesFacteursPersistanceMappeur.enregistrement(presence));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PresenceReelle> duSite(LocataireId locataire, SiteId site, LocalDate du, LocalDate au) {
        portee.appliquer(locataire);
        return depot.findFirst25000ByLocataireIdAndSiteIdAndJourBetweenOrderByJourAsc(locataire.valeur(), site.valeur(), du, au)
                .stream().map(PresencesFacteursPersistanceMappeur::presence).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PresenceReelle> desSites(LocataireId locataire, Set<SiteId> sites, LocalDate du, LocalDate au) {
        if (sites.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return depot.desSites(locataire.valeur(), new PresenceReelleDepot.FenetreSites(sites.stream().map(SiteId::valeur).toList(), du, au),
                Limit.of(LIMITE_PAR_SITE * sites.size())).stream().map(PresencesFacteursPersistanceMappeur::presence).toList();
    }
}
