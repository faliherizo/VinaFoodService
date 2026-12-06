package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.prevision.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSite;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesReellesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PresencesReellesPubliees;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** Présences réelles d'un site, lues par le port publié de la prévision (VF-31) ; en nombre de convives. */
@Component
public class PresencesReellesPilotageAdaptateur implements PresencesReellesPilotage {

    private final PresencesReellesPubliees presences;

    public PresencesReellesPilotageAdaptateur(PresencesReellesPubliees presences) {
        this.presences = presences;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 121 jours d'un site")
    public List<ValeurRepasPilotageVue> presences(LocataireId locataire, CriteresJoursSite criteres) {
        return presences.presencesReelles(locataire, criteres.site().toString(), criteres.du(), criteres.au()).stream()
                .map(presence -> new ValeurRepasPilotageVue(presence.jour(), presence.typeRepasId(), BigDecimal.valueOf(presence.nombre())))
                .toList();
    }
}
