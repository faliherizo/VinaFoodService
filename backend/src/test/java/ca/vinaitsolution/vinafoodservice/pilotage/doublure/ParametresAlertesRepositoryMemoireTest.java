package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAlertesRepository;

import java.util.UUID;

class ParametresAlertesRepositoryMemoireTest implements ParametresAlertesRepositoryContrat {

    private final ParametresAlertesRepositoryMemoire memoire = new ParametresAlertesRepositoryMemoire();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Override
    public ParametresAlertesRepository parametres() {
        return memoire;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }
}
