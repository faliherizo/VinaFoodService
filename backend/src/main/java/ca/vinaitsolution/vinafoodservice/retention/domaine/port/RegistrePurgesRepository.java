package ca.vinaitsolution.vinafoodservice.retention.domaine.port;

import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.Purge;

/** Registre des purges, en ajout seul. */
public interface RegistrePurgesRepository {

    void consigner(Purge purge);
}
