package ca.vinaitsolution.vinafoodservice.portabilite.doublure;

import ca.vinaitsolution.vinafoodservice.portabilite.application.port.ExportLecture;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.port.RegistreExportsRepository;

/** Le contrat exécuté contre la doublure en mémoire. */
class RegistreExportsMemoireTest implements RegistreExportsContrat {

    private final RegistreExportsMemoire memoire = new RegistreExportsMemoire();

    @Override
    public RegistreExportsRepository registre() {
        return memoire;
    }

    @Override
    public ExportLecture lecture() {
        return memoire;
    }
}
