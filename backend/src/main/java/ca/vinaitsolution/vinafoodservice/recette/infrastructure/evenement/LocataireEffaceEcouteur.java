package ca.vinaitsolution.vinafoodservice.recette.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.locataire.domaine.evenement.LocataireEfface;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.PurgerPhotosTenantCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.PurgerPhotosTenantGestionnaire;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Destruction d'un tenant : ses photographies quittent aussi le stockage (fichiers ou objet). */
@Component
public class LocataireEffaceEcouteur {

    private final PurgerPhotosTenantGestionnaire purge;

    public LocataireEffaceEcouteur(PurgerPhotosTenantGestionnaire purge) {
        this.purge = purge;
    }

    @EventListener
    public void purger(LocataireEfface evenement) {
        purge.traiter(new PurgerPhotosTenantCommande(evenement.locataire()));
    }
}
