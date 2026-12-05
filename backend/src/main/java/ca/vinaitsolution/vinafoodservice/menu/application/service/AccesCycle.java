package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.util.Optional;

/**
 * Cycle du tenant dont le site est dans la portée de la permission de la route (ADR 0101) ; sinon il n'existe pas pour l'appelant
 * (404, jamais 403 : on ne révèle pas l'existence d'un cycle hors portée).
 */
public record AccesCycle(CycleMenusRepository cycles, PorteeUtilisateur portee) {

    public Optional<CycleMenus> lire(LocataireId locataire, CycleId cycle, PermissionMenu permission) {
        return cycles.charger(locataire, cycle)
                .filter(trouve -> portee.autorise(permission.code(), trouve.site().valeur().toString()));
    }

    /** @throws CycleIntrouvable si le cycle est inconnu, d'un autre tenant ou hors portée */
    public CycleMenus exiger(LocataireId locataire, CycleId cycle, PermissionMenu permission) {
        return lire(locataire, cycle, permission).orElseThrow(CycleIntrouvable::new);
    }
}
