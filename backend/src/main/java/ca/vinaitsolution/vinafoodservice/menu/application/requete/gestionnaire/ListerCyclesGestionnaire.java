package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.menu.application.critere.CriteresCycles;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CycleMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerCyclesRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Cycles du tenant par page, du plus récent au plus ancien ; seuls les sites de la portée sont listés (VF-07b, CA-11). */
public class ListerCyclesGestionnaire {

    private final CycleMenusLecture lecture;
    private final PorteeUtilisateur portee;

    public ListerCyclesGestionnaire(CycleMenusLecture lecture, PorteeUtilisateur portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Page<CycleVue> traiter(ListerCyclesRequete requete) {
        Optional<Set<UUID>> autorises = portee.installationsAutorisees(PermissionMenu.LIRE.code());
        return lecture.cycles(requete.locataire(), new CriteresCycles(sites(requete.siteId(), autorises)), requete.pagination());
    }

    /** Le site demandé s'il est dans la portée (sinon aucun site), ou les sites de la portée ; vide = tout le tenant (ADR 0101). */
    private static Optional<Set<UUID>> sites(Optional<UUID> demande, Optional<Set<UUID>> autorises) {
        if (demande.isEmpty()) {
            return autorises;
        }
        UUID site = demande.get();
        boolean estAutorise = autorises.map(sitesDeLaPortee -> sitesDeLaPortee.contains(site)).orElse(true);
        return Optional.of(estAutorise ? Set.of(site) : Set.of());
    }
}
