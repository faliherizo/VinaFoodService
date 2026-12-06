package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.SurplusReemployables;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusReemployableVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Surplus réemployables publiés au menu (VF-19) : la projection du registre des surplus, RLS forcée. */
@Component
public class SurplusReemployablesAdaptateur implements SurplusReemployables {

    private final RegistresLecture registres;

    public SurplusReemployablesAdaptateur(RegistresLecture registres) {
        this.registres = registres;
    }

    @Override
    @LectureComposeeBornee(borne = "au plus « maximum » surplus (≤ 100) d'un site à un jour")
    public List<SurplusReemployableVue> reemployables(LocataireId locataire, String site, LocalDate jour, int maximum) {
        UUID id;
        try {
            id = UUID.fromString(site);
        } catch (IllegalArgumentException malForme) {
            return List.of();
        }
        return registres.surplus(locataire, new SiteId(id), jour, new Pagination(1, maximum)).elements().stream()
                .map(vue -> new SurplusReemployableVue(vue.id(), id, vue.mets().recetteId(), vue.mets().nom(), vue.mets().portions(),
                        vue.repas().jour(), vue.conservation().utiliserAuPlusTard())).toList();
    }
}
