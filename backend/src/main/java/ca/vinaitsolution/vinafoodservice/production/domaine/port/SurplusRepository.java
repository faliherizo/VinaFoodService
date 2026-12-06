package ca.vinaitsolution.vinafoodservice.production.domaine.port;

import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Surplus;

/** Registre des surplus du tenant (EF-45), en ajout seul. */
public interface SurplusRepository {

    void ajouter(Surplus surplus);
}
