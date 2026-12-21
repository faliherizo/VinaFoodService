package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.DenombrementSites;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot.InstallationDepot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** Sites actifs au jour donné (VF-32), comptés dans la portée du tenant. */
@Component
public class DenombrementSitesAdaptateur implements DenombrementSites {

    private final InstallationDepot depot;
    private final PorteeLocataire portee;

    public DenombrementSitesAdaptateur(InstallationDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public long actifsLe(LocataireId locataire, LocalDate jour) {
        portee.appliquer(locataire);
        return depot.nombreActifs(locataire.valeur(), jour);
    }
}
