package ca.vinaitsolution.vinafoodservice.portabilite.domaine.port;

import ca.vinaitsolution.vinafoodservice.portabilite.domaine.entite.DemandeExport;

/** Registre des exports complets, en ajout seul. */
public interface RegistreExportsRepository {

    void consigner(DemandeExport demande);
}
