package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AccusesAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AccusesAlertesRepository;

import java.util.UUID;

class AccusesAlertesMemoireTest implements AccusesAlertesContrat {

    private final AccusesAlertesMemoire memoire = new AccusesAlertesMemoire();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId autre = new LocataireId(UUID.randomUUID());

    @Override
    public AccusesAlertesRepository ecriture() {
        return memoire;
    }

    @Override
    public AccusesAlertesLecture lecture() {
        return memoire;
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
