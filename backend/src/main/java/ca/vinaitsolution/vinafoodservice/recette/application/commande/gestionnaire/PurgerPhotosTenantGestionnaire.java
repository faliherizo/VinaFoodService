package ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.recette.application.commande.PurgerPhotosTenantCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.port.StockagePhotos;

/**
 * Retire les binaires des photographies d'un tenant dont les lignes viennent d'être détruites : sans cela, ils survivraient à la
 * destruction hors de la base. Reprendre la destruction rejoue ce retrait sans effet de bord.
 */
public class PurgerPhotosTenantGestionnaire {

    private final StockagePhotos stockage;

    public PurgerPhotosTenantGestionnaire(StockagePhotos stockage) {
        this.stockage = stockage;
    }

    public void traiter(PurgerPhotosTenantCommande commande) {
        stockage.retirerTout(commande.locataire());
    }
}
