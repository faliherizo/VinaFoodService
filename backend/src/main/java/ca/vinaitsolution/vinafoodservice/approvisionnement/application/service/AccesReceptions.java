package ca.vinaitsolution.vinafoodservice.approvisionnement.application.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ReceptionIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/**
 * Agrégat d'une réception chargé par une commande d'écriture : celle du tenant dont le site est dans la portée de la permission de la
 * route (ADR 0101) ; sinon elle n'existe pas pour l'appelant (404).
 */
public record AccesReceptions(ReceptionRepository receptions, PorteeUtilisateur portee) {

    /** @throws ReceptionIntrouvable si la réception n'est pas commencée, est d'un autre tenant ou hors portée */
    public Reception exiger(LocataireId locataire, CommandeId commande, PermissionApprovisionnement permission) {
        return receptions.charger(locataire, commande)
                .filter(trouvee -> portee.autorise(permission.code(), trouvee.entete().origine().site().valeur().toString()))
                .orElseThrow(ReceptionIntrouvable::new);
    }
}
