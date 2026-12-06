package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.port.ParametresSynchronisationLecture;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.depot.ParametresSynchronisationDepot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Paramètres de la synchronisation lus sous la RLS du tenant. */
@Component
public class ParametresSynchronisationLectureAdaptateur implements ParametresSynchronisationLecture {

    private final ParametresSynchronisationDepot depot;
    private final PorteeLocataire portee;

    public ParametresSynchronisationLectureAdaptateur(ParametresSynchronisationDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DureeHorsLigne> duree(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(parametres -> new DureeHorsLigne(parametres.dureeHorsLigneHeures()));
    }
}
