package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ConsignerSortEnvoiCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.ConsignerSortEnvoiGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.SortEnvoisCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.SortEnvoiVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CanalEnvoi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.springframework.stereotype.Component;

/** Port publié (VF-92) : l'échec définitif de l'envoi d'un bon, signalé par le module qui l'annonce, est consigné sur la commande. */
@Component
public class SortEnvoisCommandesAdaptateur implements SortEnvoisCommandes {

    private final ConsignerSortEnvoiGestionnaire consignation;

    public SortEnvoisCommandesAdaptateur(ConsignerSortEnvoiGestionnaire consignation) {
        this.consignation = consignation;
    }

    @Override
    public void echec(LocataireId locataire, SortEnvoiVue sort) {
        consignation.traiter(new ConsignerSortEnvoiCommande(locataire, new CommandeId(sort.commande()), CanalEnvoi.valueOf(sort.canal()),
                false));
    }
}
