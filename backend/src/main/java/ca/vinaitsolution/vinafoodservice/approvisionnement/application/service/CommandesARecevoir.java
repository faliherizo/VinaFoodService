package ca.vinaitsolution.vinafoodservice.approvisionnement.application.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LireCommandeRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.LireCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ReceptionIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/**
 * Commande envoyée lue pour une requête de la réception qui exige {@code approvisionnement.recevoir} (VF-91 : lieux, substituts) : visible
 * de l'utilisateur et d'un site de la portée de cette permission (ADR 0101) ; sinon elle n'existe pas pour l'appelant (404).
 */
public record CommandesARecevoir(LireCommandeGestionnaire commandes, PorteeUtilisateur portee) {

    /** @throws ReceptionIntrouvable si la commande est inconnue, non envoyée, d'un autre tenant ou hors portée */
    public CommandeDetailVue exiger(LocataireId locataire, CommandeId commande) {
        return commandes.traiter(new LireCommandeRequete(locataire, commande))
                .filter(detail -> EtatCommandeFournisseur.ENVOYEE.name().equals(detail.commande().bilan().etat()))
                .filter(detail -> portee.autorise(PermissionApprovisionnement.RECEVOIR.code(),
                        detail.commande().destination().siteId().toString()))
                .orElseThrow(ReceptionIntrouvable::new);
    }
}
