package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AccusesAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.AccusesAlertesContrat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AccusesAlertesRepository;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

class AccusesAlertesAdaptateurTest extends IntegrationPostgres implements AccusesAlertesContrat {

    @Autowired
    private AccusesAlertesRepository ecriture;
    @Autowired
    private AccusesAlertesLecture lecture;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId autre = new LocataireId(UUID.randomUUID());

    @Override
    public AccusesAlertesRepository ecriture() {
        return ecriture;
    }

    @Override
    public AccusesAlertesLecture lecture() {
        return lecture;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }

    @Override
    public LocataireId autreLocataire() {
        return autre;
    }
}
