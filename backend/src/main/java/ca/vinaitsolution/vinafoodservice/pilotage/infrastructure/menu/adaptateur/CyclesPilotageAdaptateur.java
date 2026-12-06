package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.menu.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CyclesPublies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CyclesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DecompteSitePilotageVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Cycles de menus en validation par site, publiés par le menu (VF-08). */
@Component
public class CyclesPilotageAdaptateur implements CyclesPilotage {

    private final CyclesPublies cycles;

    public CyclesPilotageAdaptateur(CyclesPublies cycles) {
        this.cycles = cycles;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    public List<DecompteSitePilotageVue> enValidation(LocataireId locataire, Set<UUID> sites) {
        return cycles.enValidation(locataire, sites).stream().map(site -> new DecompteSitePilotageVue(site.siteId(), site.nombre()))
                .toList();
    }
}
