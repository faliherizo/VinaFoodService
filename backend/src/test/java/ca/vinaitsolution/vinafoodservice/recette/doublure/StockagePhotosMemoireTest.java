package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.recette.application.port.StockagePhotos;

class StockagePhotosMemoireTest implements StockagePhotosContrat {

    private final StockagePhotosMemoire memoire = new StockagePhotosMemoire();

    @Override
    public StockagePhotos stockage() {
        return memoire;
    }
}
