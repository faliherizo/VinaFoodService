package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AvisAlertesRepository;

import java.util.UUID;

class AvisAlertesMemoireTest implements AvisAlertesContrat {

    private final AvisAlertesMemoire memoire = new AvisAlertesMemoire();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId autre = new LocataireId(UUID.randomUUID());

    @Override
    public AvisAlertesRepository ecriture() {
        return memoire;
    }

    @Override
    public AvisAlertesLecture lecture() {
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
