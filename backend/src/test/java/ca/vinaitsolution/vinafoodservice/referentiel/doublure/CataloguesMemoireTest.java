package ca.vinaitsolution.vinafoodservice.referentiel.doublure;

import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.ValeurCatalogueRepository;

class CataloguesMemoireTest implements CataloguesContrat {

    private final CataloguesMemoire memoire = new CataloguesMemoire();

    @Override
    public CatalogueRepository catalogues() {
        return memoire;
    }

    @Override
    public ValeurCatalogueRepository valeurs() {
        return memoire;
    }

    @Override
    public CorrespondanceRepository correspondances() {
        return memoire;
    }
}
