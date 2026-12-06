package ca.vinaitsolution.vinafoodservice.menu.infrastructure.production.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SurplusMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SurplusMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.application.port.SurplusReemployables;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/** Couche anticorruption vers la production (port publié {@link SurplusReemployables}) : les surplus réemployables d'un site (EF-48). */
@Component
public class SurplusMenuAdaptateur implements SurplusMenu {

    private final SurplusReemployables surplus;

    public SurplusMenuAdaptateur(SurplusReemployables surplus) {
        this.surplus = surplus;
    }

    @Override
    @LectureComposeeBornee(borne = "au plus 100 surplus d'un site à un jour")
    public List<SurplusMenuVue> utilisables(LocataireId locataire, SiteId site, LocalDate jour) {
        return surplus.reemployables(locataire, site.valeur().toString(), jour, MAXIMUM).stream()
                .map(vue -> new SurplusMenuVue(vue.id(), vue.recetteId(), vue.nomMets(), vue.portions(), vue.jour(),
                        vue.utiliserAuPlusTard())).toList();
    }
}
