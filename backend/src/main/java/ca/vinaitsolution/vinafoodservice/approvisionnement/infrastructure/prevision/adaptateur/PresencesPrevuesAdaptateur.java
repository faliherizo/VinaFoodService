package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.prevision.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.PresencesPrevues;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.PresencesPrevuesVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RepasDate;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PrevisionsPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesPublieesVue;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/** Présences prévues vues de l'approvisionnement : le port publié du module prevision (VF-16), indexé par repas. */
@Component
public class PresencesPrevuesAdaptateur implements PresencesPrevues {

    private final PrevisionsPubliees previsions;

    public PresencesPrevuesAdaptateur(PrevisionsPubliees previsions) {
        this.previsions = previsions;
    }

    @Override
    public PresencesPrevuesVue prevues(LocataireId locataire, SiteId site, PeriodeBesoins periode) {
        PresencesPublieesVue publiees = previsions.presencesPrevues(locataire, site.valeur().toString(), periode.du(), periode.au());
        return new PresencesPrevuesVue(publiees.strategie(), publiees.typesRepasDesignes(), publiees.repas().stream()
                .collect(Collectors.toMap(repas -> new RepasDate(repas.jour(), new TypeRepasId(repas.typeRepasId())),
                        PresencesPublieesVue.Repas::presences, Integer::sum)));
    }
}
