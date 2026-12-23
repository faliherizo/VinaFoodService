package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.FacteurPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.FacteurRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot.FacteurDepot;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.mappeur.PresencesFacteursPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Facteurs de prévision du tenant (ADR 0009) : ajout et retrait, dans la portée du tenant. */
@Repository
public class FacteurRepositoryAdaptateur implements FacteurRepository {

    private final FacteurDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public FacteurRepositoryAdaptateur(FacteurDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(FacteurPrevision facteur) {
        portee.appliquer(facteur.locataire());
        entites.persist(PresencesFacteursPersistanceMappeur.enregistrement(facteur));
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FacteurPrevision> charger(LocataireId locataire, FacteurId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(PresencesFacteursPersistanceMappeur::facteur);
    }

    @Override
    @Transactional
    public void retirer(LocataireId locataire, FacteurId id) {
        portee.appliquer(locataire);
        depot.deleteByLocataireIdAndId(locataire.valeur(), id.valeur());
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacteurPrevision> duSite(LocataireId locataire, SiteId site, LocalDate du, LocalDate au) {
        portee.appliquer(locataire);
        return depot.findFirst1000ByLocataireIdAndSiteIdAndDuLessThanEqualAndAuGreaterThanEqualOrderByDuAscIdAsc(locataire.valeur(),
                site.valeur(), au, du).stream().map(PresencesFacteursPersistanceMappeur::facteur).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacteurPrevision> desSites(LocataireId locataire, Set<SiteId> sites, LocalDate du, LocalDate au) {
        if (sites.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return depot.findFirst1000ByLocataireIdAndSiteIdInAndDuLessThanEqualAndAuGreaterThanEqualOrderByDuAscIdAsc(locataire.valeur(),
                sites.stream().map(SiteId::valeur).toList(), au, du).stream().map(PresencesFacteursPersistanceMappeur::facteur).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long compter(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.countByLocataireId(locataire.valeur());
    }
}
