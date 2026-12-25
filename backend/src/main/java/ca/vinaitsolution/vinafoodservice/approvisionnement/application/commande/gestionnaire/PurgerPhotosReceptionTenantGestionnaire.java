package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.PurgerPhotosReceptionTenantCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StockagePhotosReception;

/** Retire les binaires des photos de non-conformité d'un tenant détruit (VF-91, ADR 0017) : les lignes, elles, partent avec la base. */
public class PurgerPhotosReceptionTenantGestionnaire {

    private final StockagePhotosReception stockage;

    public PurgerPhotosReceptionTenantGestionnaire(StockagePhotosReception stockage) {
        this.stockage = stockage;
    }

    public void traiter(PurgerPhotosReceptionTenantCommande commande) {
        stockage.retirerTout(commande.locataire());
    }
}
