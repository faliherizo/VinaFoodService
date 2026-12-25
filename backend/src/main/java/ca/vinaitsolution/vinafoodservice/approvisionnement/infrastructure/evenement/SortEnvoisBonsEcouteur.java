package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ConsignerSortEnvoiCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CanalEnvoi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.publication.adaptateur.SortEnvoisCommandesAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.evenement.EnvoiBonAbandonne;
import ca.vinaitsolution.vinafoodservice.integration.domaine.evenement.EnvoiBonAccuse;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Sort de l'envoi d'un bon par API (VF-92, EF-37 ; ADR 0206), publié par le module integration hors transaction : l'abandon met la
 * commande en « Envoi en échec » pour ce canal ; l'accusé lève cet échec ; le sort d'un bon dépassé par un avenant est sans effet.
 * Consigné dans une transaction propre, qui n'interrompt pas l'expédition des autres bons.
 */
@Component
public class SortEnvoisBonsEcouteur {

    private final SortEnvoisCommandesAdaptateur sorts;

    public SortEnvoisBonsEcouteur(SortEnvoisCommandesAdaptateur sorts) {
        this.sorts = sorts;
    }

    @EventListener
    public void consigner(EnvoiBonAbandonne evenement) {
        sorts.consigner(new ConsignerSortEnvoiCommande(evenement.locataire(), new CommandeId(evenement.commande()), CanalEnvoi.API,
                evenement.avenant(), false));
    }

    @EventListener
    public void consigner(EnvoiBonAccuse evenement) {
        sorts.consigner(new ConsignerSortEnvoiCommande(evenement.locataire(), new CommandeId(evenement.commande()), CanalEnvoi.API,
                evenement.avenant(), true));
    }
}
