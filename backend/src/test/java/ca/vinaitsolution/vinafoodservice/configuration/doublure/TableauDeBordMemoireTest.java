package ca.vinaitsolution.vinafoodservice.configuration.doublure;

import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.TableauDeBordRepository;

/** Le contrat exécuté contre la doublure en mémoire. */
class TableauDeBordMemoireTest implements TableauDeBordRepositoryContrat {

    private final TableauDeBordMemoire memoire = new TableauDeBordMemoire();

    @Override
    public TableauDeBordRepository tableaux() {
        return memoire;
    }
}
