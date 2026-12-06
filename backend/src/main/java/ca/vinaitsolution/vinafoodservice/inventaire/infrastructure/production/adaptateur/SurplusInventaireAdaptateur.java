package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.production.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SurplusInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.SurplusInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;
import ca.vinaitsolution.vinafoodservice.production.application.port.SurplusPublies;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusPublieVue;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Couche anticorruption vers le port publié des surplus du module production : aucun de ses types ne traverse la frontière. */
@Component
public class SurplusInventaireAdaptateur implements SurplusInventaire {

    private final SurplusPublies surplus;

    public SurplusInventaireAdaptateur(SurplusPublies surplus) {
        this.surplus = surplus;
    }

    @Override
    public Optional<SurplusInventaireVue> surplus(LocataireId locataire, SurplusId surplus) {
        return this.surplus.surplus(locataire, surplus.valeur().toString()).map(SurplusInventaireAdaptateur::vue);
    }

    @Override
    @LectureComposeeBornee(borne = "100 surplus utilisables d'un site à un jour")
    public List<SurplusInventaireVue> utilisables(LocataireId locataire, SiteId site, LocalDate jour) {
        return surplus.utilisables(locataire, site.valeur().toString(), jour, MAXIMUM_UTILISABLES).stream()
                .map(SurplusInventaireAdaptateur::vue).toList();
    }

    private static SurplusInventaireVue vue(SurplusPublieVue publie) {
        return new SurplusInventaireVue(publie.id(), publie.siteId(), publie.nomMets(), publie.portions(), publie.jour(),
                publie.utiliserAuPlusTard());
    }
}
