package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.TraitementsAnomaliesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.TraitementsAnomaliesRepository;

import java.util.UUID;

class TraitementsAnomaliesMemoireTest implements TraitementsAnomaliesContrat {

    private final TraitementsAnomaliesMemoire memoire = new TraitementsAnomaliesMemoire();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId autre = new LocataireId(UUID.randomUUID());

    @Override
    public TraitementsAnomaliesRepository ecriture() {
        return memoire;
    }

    @Override
    public TraitementsAnomaliesLecture lecture() {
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
