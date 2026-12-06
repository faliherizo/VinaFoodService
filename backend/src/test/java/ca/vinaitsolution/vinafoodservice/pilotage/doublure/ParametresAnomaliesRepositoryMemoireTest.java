package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAnomaliesRepository;

import java.util.UUID;

class ParametresAnomaliesRepositoryMemoireTest implements ParametresAnomaliesRepositoryContrat {

    private final ParametresAnomaliesRepositoryMemoire memoire = new ParametresAnomaliesRepositoryMemoire();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Override
    public ParametresAnomaliesRepository parametres() {
        return memoire;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }
}
