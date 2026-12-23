package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.prevision.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.mappeur.ParSiteMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DecompteSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PrevisionsDesSitesPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesPublieesVue;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Présences prévues d'un jour, publiées par la prévision (VF-16, stratégie du tenant) pour tous les sites en une lecture (VF-81, ADR
 * 0163), sommées sur les repas de chaque site ; un site sans prévision est absent.
 */
@Component
public class PresencesPilotageAdaptateur implements PresencesPilotage {

    private static final PresencesPublieesVue AUCUNE = new PresencesPublieesVue("", false, List.of());

    private final PrevisionsDesSitesPubliees previsions;

    public PresencesPilotageAdaptateur(PrevisionsDesSitesPubliees previsions) {
        this.previsions = previsions;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; la prévision d'un seul jour, chaque source lue une fois pour tous les sites")
    public List<DecompteSitePilotageVue> presences(LocataireId locataire, Set<UUID> sites, LocalDate jour) {
        if (sites.isEmpty()) {
            return List.of();
        }
        Map<String, PresencesPublieesVue> prevues = previsions.presencesPrevues(locataire, ParSiteMappeur.textes(sites), jour,
                jour);
        return sites.stream().map(site -> new Prevue(site, prevues.getOrDefault(site.toString(), AUCUNE).repas()))
                .filter(prevue -> !prevue.repas().isEmpty())
                .map(prevue -> new DecompteSitePilotageVue(prevue.site(), prevue.repas().stream()
                        .mapToLong(PresencesPublieesVue.Repas::presences).sum())).toList();
    }

    /** Repas prévus d'un site. */
    private record Prevue(UUID site, List<PresencesPublieesVue.Repas> repas) {
    }
}
