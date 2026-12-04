package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ListePrixRepository;

class ListePrixRepositoryMemoireTest implements ListePrixRepositoryContrat {

    private final ListePrixRepositoryMemoire memoire = new ListePrixRepositoryMemoire();

    @Override
    public ListePrixRepository listes() {
        return memoire;
    }
}
