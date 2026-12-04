package ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.RetirerJourneeExceptionCommande;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

/** Retire la journée d'exception d'un jour du cycle (VF-07b, CA-9) ; sans effet s'il n'y en avait pas. */
public class RetirerJourneeExceptionGestionnaire {

    private final CycleMenusRepository cycles;
    private final PorteeUtilisateur portee;

    public RetirerJourneeExceptionGestionnaire(CycleMenusRepository cycles, PorteeUtilisateur portee) {
        this.cycles = cycles;
        this.portee = portee;
    }

    public void traiter(RetirerJourneeExceptionCommande commande) {
        CycleMenus cycle = cycles.charger(commande.locataire(), commande.cycle())
                .filter(trouve -> portee.autorise(PermissionMenu.ECRIRE.code(), trouve.site().valeur().toString()))
                .orElseThrow(CycleIntrouvable::new);
        cycle.retirerException(commande.jour());
        cycles.mettreAJour(cycle);
    }
}
