package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.PurgerPhotosReceptionTenantCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.PurgerPhotosReceptionTenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.evenement.LocataireEfface;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Destruction d'un tenant : les photos de non-conformité de ses réceptions quittent aussi le stockage (VF-91, ADR 0017). */
@Component
public class PhotosReceptionLocataireEffaceEcouteur {

    private final PurgerPhotosReceptionTenantGestionnaire purge;

    public PhotosReceptionLocataireEffaceEcouteur(PurgerPhotosReceptionTenantGestionnaire purge) {
        this.purge = purge;
    }

    @EventListener
    public void purger(LocataireEfface evenement) {
        purge.traiter(new PurgerPhotosReceptionTenantCommande(evenement.locataire()));
    }
}
