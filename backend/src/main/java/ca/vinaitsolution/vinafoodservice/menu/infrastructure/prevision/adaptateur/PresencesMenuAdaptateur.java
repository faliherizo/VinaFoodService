package ca.vinaitsolution.vinafoodservice.menu.infrastructure.prevision.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PresencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresencesPrevuesVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PresencesPrevues;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PrevisionsPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesPublieesVue;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/** Couche anticorruption vers le port publié de la prévision (VF-16) : présences prévues de la période, indexées par repas daté. */
@Component
public class PresencesMenuAdaptateur implements PresencesMenu {

    private final PrevisionsPubliees previsions;

    public PresencesMenuAdaptateur(PrevisionsPubliees previsions) {
        this.previsions = previsions;
    }

    @Override
    public PresencesPrevuesVue prevues(LocataireId locataire, SiteId site, Horizon periode) {
        PresencesPublieesVue publiees = previsions.presencesPrevues(locataire, site.valeur().toString(), periode.du(), periode.au());
        return new PresencesPrevuesVue(publiees.strategie(), publiees.repas().stream().collect(Collectors.toMap(
                repas -> new PresencesPrevues.RepasPrevu(repas.jour(), new TypeRepasId(repas.typeRepasId())),
                PresencesPublieesVue.Repas::presences, Integer::sum)));
    }
}
