package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.prevision.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesConvivesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PresencesConvivesPilotageVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PresencesConvivesPubliees;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Présences réelles, et prévues à défaut, des sites, lues par le port publié de la prévision (VF-51, ADR 0179). */
@Component
public class PresencesConvivesPilotageAdaptateur implements PresencesConvivesPilotage {

    private final PresencesConvivesPubliees presences;

    public PresencesConvivesPilotageAdaptateur(PresencesConvivesPubliees presences) {
        this.presences = presences;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; ≤ 366 jours ; une requête des présences réelles, une des cédules")
    public Map<UUID, PresencesConvivesPilotageVue> presences(LocataireId locataire, CriteresJoursSites criteres) {
        Map<UUID, PresencesConvivesPilotageVue> parSite = new LinkedHashMap<>();
        presences.presences(locataire, new PresencesConvivesPubliees.Demande(criteres.sites(), criteres.du(), criteres.au()))
                .forEach((site, lues) -> parSite.put(site, new PresencesConvivesPilotageVue(lues.reelles(), lues.prevues(),
                        lues.joursPrevus())));
        return parSite;
    }
}
