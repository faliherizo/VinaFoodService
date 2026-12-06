package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.ConsignerProductionCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.ConsignerProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.evenement.ProductionEnregistree;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Production enregistrée ou corrigée (VF-13 → inventaire, ADR 0131) : sortie des ingrédients de la différence de portions. */
@Component
public class ProductionEnregistreeEcouteur {

    private final ConsignerProductionGestionnaire consignation;

    public ProductionEnregistreeEcouteur(ConsignerProductionGestionnaire consignation) {
        this.consignation = consignation;
    }

    @EventListener
    public void consigner(ProductionEnregistree evenement) {
        consignation.traiter(new ConsignerProductionCommande(evenement.locataire(), new SiteId(evenement.repas().siteId()),
                new ConsignerProductionCommande.Produite(new RecetteId(evenement.recetteId()), evenement.portions(),
                        evenement.portionsPrecedentes()), evenement.productionId()));
    }
}
