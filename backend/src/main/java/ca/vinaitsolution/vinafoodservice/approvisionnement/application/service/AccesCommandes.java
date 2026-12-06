package ca.vinaitsolution.vinafoodservice.approvisionnement.application.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/**
 * Agrégat d'une commande chargé par une <strong>commande</strong> (les requêtes lisent des projections, ADR 0003) : la commande du
 * tenant dont le site est dans la portée de la permission de la route (ADR 0101) ; sinon elle n'existe pas pour l'appelant (404).
 */
public record AccesCommandes(CommandeRepository commandes, PorteeUtilisateur portee) {

    /** @throws CommandeIntrouvable si la commande est inconnue, d'un autre tenant ou hors portée */
    public CommandeFournisseur exiger(LocataireId locataire, CommandeId commande, PermissionApprovisionnement permission) {
        return commandes.charger(locataire, commande)
                .filter(trouvee -> portee.autorise(permission.code(), trouvee.entete().site().valeur().toString()))
                .orElseThrow(CommandeIntrouvable::new);
    }
}
