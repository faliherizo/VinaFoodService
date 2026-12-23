package ca.vinaitsolution.vinafoodservice.incident.doublure;

import ca.vinaitsolution.vinafoodservice.incident.application.port.EvenementSecuriteLecture;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.EvenementSecuriteRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.ParametresDetectionRepository;

/** Le contrat exécuté contre les doublures en mémoire. */
class IncidentMemoireTest implements IncidentRegistresContrat {

    private final EvenementSecuriteMemoire memoire = new EvenementSecuriteMemoire();
    private final ParametresDetectionMemoire seuils = new ParametresDetectionMemoire();

    @Override
    public EvenementSecuriteRepository evenements() {
        return memoire;
    }

    @Override
    public EvenementSecuriteLecture lecture() {
        return memoire;
    }

    @Override
    public ParametresDetectionRepository seuils() {
        return seuils;
    }
}
