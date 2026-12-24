package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Cedule;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.CeduleDejaDefinie;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.LectureCedulesTropVaste;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.CeduleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot.CeduleDepot;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.mappeur.PrevisionPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/** Cédules du tenant (ADR 0009) : ajout seul, dans la portée du tenant. */
@Repository
public class CeduleRepositoryAdaptateur implements CeduleRepository {

    private final CeduleDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public CeduleRepositoryAdaptateur(CeduleDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Cedule cedule) {
        portee.appliquer(cedule.locataire());
        try {
            entites.persist(PrevisionPersistanceMappeur.enregistrement(cedule));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, CeduleDejaDefinie::new);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Cedule> desContingents(LocataireId locataire, Collection<ContingentId> contingents) {
        if (contingents.size() > CONTINGENTS_MAX) {
            throw new LectureCedulesTropVaste();
        }
        portee.appliquer(locataire);
        return depot.findFirst1000ByLocataireIdAndContingentIdInOrderByPremiereArriveeAscIdAsc(locataire.valeur(),
                contingents.stream().map(ContingentId::valeur).toList()).stream().map(PrevisionPersistanceMappeur::cedule).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Cedule> duSite(LocataireId locataire, SiteId site) {
        portee.appliquer(locataire);
        return depot.findFirst1000ByLocataireIdAndSiteIdOrderByPremiereArriveeAscIdAsc(locataire.valeur(), site.valeur()).stream()
                .map(PrevisionPersistanceMappeur::cedule).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Cedule> desSites(LocataireId locataire, Set<SiteId> sites) {
        if (sites.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return depot.findFirst1000ByLocataireIdAndSiteIdInOrderByPremiereArriveeAscIdAsc(locataire.valeur(),
                sites.stream().map(SiteId::valeur).toList()).stream().map(PrevisionPersistanceMappeur::cedule).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long compterCedules(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.countByLocataireId(locataire.valeur());
    }
}
