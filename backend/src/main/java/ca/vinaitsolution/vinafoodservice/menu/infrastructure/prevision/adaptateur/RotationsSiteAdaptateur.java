package ca.vinaitsolution.vinafoodservice.menu.infrastructure.prevision.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.RotationsSite;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CeduleCalageVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresenceContingentVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresencesJourVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.CedulesSite;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/** Couche anticorruption vers le port publié du module prevision : aucun de ses types ne traverse la frontière. */
@Component
public class RotationsSiteAdaptateur implements RotationsSite {

    private final CedulesSite cedules;

    public RotationsSiteAdaptateur(CedulesSite cedules) {
        this.cedules = cedules;
    }

    @Override
    public List<CeduleCalageVue> rotations(LocataireId locataire, SiteId site, LocalDate jour) {
        return cedules.rotations(locataire, site.valeur().toString(), jour).stream()
                .map(rotation -> new CeduleCalageVue(rotation.contingentId(), rotation.nom(), rotation.joursPresents(),
                        rotation.joursAbsents())).toList();
    }

    @Override
    public List<PresencesJourVue> presences(LocataireId locataire, SiteId site, LocalDate du, LocalDate au) {
        return cedules.presences(locataire, site.valeur().toString(), du, au).stream()
                .map(jour -> new PresencesJourVue(jour.jour(), jour.contingents().stream()
                        .map(present -> new PresenceContingentVue(present.id(), present.nom(), present.effectif())).toList()))
                .toList();
    }
}
