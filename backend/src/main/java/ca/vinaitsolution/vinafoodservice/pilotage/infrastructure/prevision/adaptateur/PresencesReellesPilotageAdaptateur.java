package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.prevision.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.mappeur.ParSiteMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesReellesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PresencesReellesPubliees;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Présences réelles de plusieurs sites, lues en une fois par le port publié de la prévision (VF-31, VF-34b) ; en nombre de convives. */
@Component
public class PresencesReellesPilotageAdaptateur implements PresencesReellesPilotage {

    private final PresencesReellesPubliees presences;

    public PresencesReellesPilotageAdaptateur(PresencesReellesPubliees presences) {
        this.presences = presences;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 121 jours")
    public Map<UUID, List<ValeurRepasPilotageVue>> presences(LocataireId locataire, CriteresJoursSites criteres) {
        return ParSiteMappeur.traduire(presences.presencesReelles(locataire, ParSiteMappeur.textes(criteres.sites()), criteres.du(),
                criteres.au()), presence -> new ValeurRepasPilotageVue(presence.jour(), presence.typeRepasId(),
                BigDecimal.valueOf(presence.nombre())));
    }
}
