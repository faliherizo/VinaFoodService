package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.prevision.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DecompteSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PrevisionsPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesPublieesVue;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Présences prévues d'un jour, publiées par la prévision (VF-16, stratégie du tenant), sommées sur les repas de chaque site. */
@Component
public class PresencesPilotageAdaptateur implements PresencesPilotage {

    private final PrevisionsPubliees previsions;

    public PresencesPilotageAdaptateur(PrevisionsPubliees previsions) {
        this.previsions = previsions;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, la prévision d'un seul jour")
    public List<DecompteSitePilotageVue> presences(LocataireId locataire, Set<UUID> sites, LocalDate jour) {
        return sites.stream().map(site -> presences(locataire, site, jour)).flatMap(Optional::stream).toList();
    }

    private Optional<DecompteSitePilotageVue> presences(LocataireId locataire, UUID site, LocalDate jour) {
        List<PresencesPublieesVue.Repas> repas = previsions.presencesPrevues(locataire, site.toString(), jour, jour).repas();
        return repas.isEmpty() ? Optional.empty() : Optional.of(new DecompteSitePilotageVue(site,
                repas.stream().mapToLong(PresencesPublieesVue.Repas::presences).sum()));
    }
}
