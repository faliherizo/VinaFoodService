package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;


/**
 * Agrégat d'un cycle chargé par une <strong>commande</strong> (les requêtes lisent des projections : {@link AccesLectureCycle},
 * ADR 0003) : le cycle du tenant dont le site est dans la portée de la permission de la route (ADR 0101) ; sinon il n'existe pas
 * pour l'appelant (404, jamais 403 : on ne révèle pas l'existence d'un cycle hors portée).
 */
public record AccesCycle(CycleMenusRepository cycles, PorteeUtilisateur portee) {

    /** @throws CycleIntrouvable si le cycle est inconnu, d'un autre tenant ou hors portée */
    public CycleMenus exiger(LocataireId locataire, CycleId cycle, PermissionMenu permission) {
        return cycles.charger(locataire, cycle)
                .filter(trouve -> portee.autorise(permission.code(), trouve.site().valeur().toString()))
                .orElseThrow(CycleIntrouvable::new);
    }
}
