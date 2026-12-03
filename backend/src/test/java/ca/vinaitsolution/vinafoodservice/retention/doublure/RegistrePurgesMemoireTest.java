package ca.vinaitsolution.vinafoodservice.retention.doublure;

import ca.vinaitsolution.vinafoodservice.retention.application.port.PurgeLecture;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.RegistrePurgesRepository;

/** Le contrat exécuté contre la doublure en mémoire. */
class RegistrePurgesMemoireTest implements RegistrePurgesContrat {

    private final RegistrePurgesMemoire memoire = new RegistrePurgesMemoire();

    @Override
    public RegistrePurgesRepository registre() {
        return memoire;
    }

    @Override
    public PurgeLecture lecture() {
        return memoire;
    }
}
