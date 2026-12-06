package ca.vinaitsolution.vinafoodservice.audit.doublure;

import ca.vinaitsolution.vinafoodservice.audit.application.port.TracesSaisiesLecture;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.TracesSaisiesRepository;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.UUID;

class TracesSaisiesMemoireTest implements TracesSaisiesContrat {

    private final TracesSaisiesMemoire memoire = new TracesSaisiesMemoire();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId autre = new LocataireId(UUID.randomUUID());

    @Override
    public TracesSaisiesRepository ecriture() {
        return memoire;
    }

    @Override
    public TracesSaisiesLecture lecture() {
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
