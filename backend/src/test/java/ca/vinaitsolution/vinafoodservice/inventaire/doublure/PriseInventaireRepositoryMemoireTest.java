package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.PriseInventaireRepository;

class PriseInventaireRepositoryMemoireTest implements PriseInventaireRepositoryContrat {

    private final PriseInventaireRepositoryMemoire memoire = new PriseInventaireRepositoryMemoire();

    @Override
    public PriseInventaireRepository prises() {
        return memoire;
    }
}
