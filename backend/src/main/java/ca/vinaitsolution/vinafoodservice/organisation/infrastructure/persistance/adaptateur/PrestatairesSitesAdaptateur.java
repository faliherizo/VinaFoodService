package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PrestatairesSites;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationPrestataireVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PrestataireSiteVue;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot.AffectationSiteDepot;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur.PartenairePersistanceMappeur;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Prestataires des sites à un jour, sous la portée du tenant ; au plus un par site, 200 sites au plus. Affectations datées d'un
 * intervalle (VF-45), 200 au plus.
 */
@Repository
public class PrestatairesSitesAdaptateur implements PrestatairesSites {

    private static final Limit BORNE = Limit.of(ReferentielBorne.MAXIMUM);

    private final AffectationSiteDepot depot;
    private final PorteeLocataire portee;

    public PrestatairesSitesAdaptateur(AffectationSiteDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<PrestataireSiteVue> prestataires(LocataireId locataire, LocalDate jour) {
        portee.appliquer(locataire);
        return depot.prestataires(locataire.valeur(), jour, BORNE);
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<AffectationPrestataireVue> affectations(LocataireId locataire, LocalDate du, LocalDate au) {
        portee.appliquer(locataire);
        return depot.affectationsDesPrestataires(locataire.valeur(), du, au, BORNE).stream().map(PartenairePersistanceMappeur::vue).toList();
    }
}
