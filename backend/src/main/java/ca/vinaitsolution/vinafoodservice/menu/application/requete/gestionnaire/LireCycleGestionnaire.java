package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CycleMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.LireCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleDetailVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.util.Optional;

/** Un cycle et ses journées d'exception ; vide s'il est inconnu, d'un autre tenant ou d'un site hors portée. */
public class LireCycleGestionnaire {

    private final CycleMenusLecture lecture;
    private final PorteeUtilisateur portee;

    public LireCycleGestionnaire(CycleMenusLecture lecture, PorteeUtilisateur portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Optional<CycleDetailVue> traiter(LireCycleRequete requete) {
        return lecture.cycle(requete.locataire(), requete.cycle())
                .filter(detail -> portee.autorise(PermissionMenu.LIRE.code(), detail.cycle().siteId().toString()));
    }
}
