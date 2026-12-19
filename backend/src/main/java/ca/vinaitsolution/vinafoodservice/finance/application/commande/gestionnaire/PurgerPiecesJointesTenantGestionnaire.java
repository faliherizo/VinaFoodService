package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.finance.application.commande.PurgerPiecesJointesTenantCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.StockagePiecesJointes;

/** Retire les binaires des pièces jointes d'un tenant détruit (VF-41, ADR 0017) : les lignes, elles, partent avec la base. */
public class PurgerPiecesJointesTenantGestionnaire {

    private final StockagePiecesJointes stockage;

    public PurgerPiecesJointesTenantGestionnaire(StockagePiecesJointes stockage) {
        this.stockage = stockage;
    }

    public void traiter(PurgerPiecesJointesTenantCommande commande) {
        stockage.retirerTout(commande.locataire());
    }
}
