package ca.vinaitsolution.vinafoodservice.menu.infrastructure.production.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PortionsServiesMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ServiceObserve;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.production.application.port.PortionsServiesPubliees;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Couche anticorruption vers la production (port publié {@link PortionsServiesPubliees}, VF-17) : les portions servies de chaque mets
 * au site ; au-delà de la borne de la production, son refus (422) remonte tel quel.
 */
@Component
public class PortionsServiesMenuAdaptateur implements PortionsServiesMenu {

    private final PortionsServiesPubliees portions;

    public PortionsServiesMenuAdaptateur(PortionsServiesPubliees portions) {
        this.portions = portions;
    }

    @Override
    @LectureComposeeBornee(borne = "25 000 lignes au plus, borne de la production")
    public List<ServiceObserve> servies(LocataireId locataire, SiteId site, LocalDate du, LocalDate au) {
        return portions.servies(locataire, new PortionsServiesPubliees.Demande(site.valeur(), du, au, Set.of())).stream()
                .map(vue -> new ServiceObserve(vue.jour(), new TypeRepasId(vue.typeRepasId()), new RecetteId(vue.recetteId()),
                        vue.servies())).toList();
    }
}
