package ca.vinaitsolution.vinafoodservice.finance.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.finance.application.commande.PurgerPiecesJointesTenantCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.PurgerPiecesJointesTenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.evenement.LocataireEfface;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Destruction d'un tenant : les pièces jointes de ses demandes quittent aussi le stockage (fichiers ou objet ; VF-41, ADR 0017). */
@Component
public class PiecesJointesLocataireEffaceEcouteur {

    private final PurgerPiecesJointesTenantGestionnaire purge;

    public PiecesJointesLocataireEffaceEcouteur(PurgerPiecesJointesTenantGestionnaire purge) {
        this.purge = purge;
    }

    @EventListener
    public void purger(LocataireEfface evenement) {
        purge.traiter(new PurgerPiecesJointesTenantCommande(evenement.locataire()));
    }
}
