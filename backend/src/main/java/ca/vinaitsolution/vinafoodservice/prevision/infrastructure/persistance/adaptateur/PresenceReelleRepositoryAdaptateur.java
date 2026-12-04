package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.PresenceReelleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot.PresenceReelleDepot;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.PresenceReelleJpa;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.mappeur.PresencesFacteursPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.sql.PrevisionSql;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Présences réelles du tenant (ADR 0009) : une par repas, corrigée sur place par une écriture native unique, dans la portée du tenant. */
@Repository
public class PresenceReelleRepositoryAdaptateur implements PresenceReelleRepository {

    private final PresenceReelleDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public PresenceReelleRepositoryAdaptateur(PresenceReelleDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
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
        PresenceReelleJpa.Cle cle = PresencesFacteursPersistanceMappeur.cle(presence);
        PresenceReelleJpa.Saisie saisie = PresencesFacteursPersistanceMappeur.saisie(presence);
        entites.createNativeQuery(PrevisionSql.ENREGISTREMENT_PRESENCE).setParameter("locataire", cle.locataireId())
                .setParameter("id", cle.id()).setParameter("site", cle.siteId()).setParameter("jour", cle.jour())
                .setParameter("type", cle.typeRepasId()).setParameter("nombre", saisie.nombre()).setParameter("par", saisie.par())
                .setParameter("le", saisie.le()).executeUpdate();
        entites.clear();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PresenceReelle> duSite(LocataireId locataire, SiteId site, LocalDate du, LocalDate au) {
        portee.appliquer(locataire);
        return depot.findFirst25000ByLocataireIdAndSiteIdAndJourBetweenOrderByJourAsc(locataire.valeur(), site.valeur(), du, au)
                .stream().map(PresencesFacteursPersistanceMappeur::presence).toList();
    }
}
