package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PlafondLicences;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot.AccesFonctionnelDepot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Plafond de licences de l'offre du tenant, lu dans la portée du tenant lui-même : la RLS ne lui montre que sa ligne du registre et
 * l'offre qu'elle désigne (ADR 0020). Sans offre ou sans plafond : aucune limite.
 */
@Component
public class PlafondLicencesAdaptateur implements PlafondLicences {

    private final AccesFonctionnelDepot depot;
    private final PorteeLocataire portee;

    public PlafondLicencesAdaptateur(AccesFonctionnelDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Integer> plafond(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.plafondLicences(locataire.valeur());
    }
}
