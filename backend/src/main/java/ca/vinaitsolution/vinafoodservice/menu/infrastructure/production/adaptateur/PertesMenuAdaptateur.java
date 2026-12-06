package ca.vinaitsolution.vinafoodservice.menu.infrastructure.production.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PertesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ProductionObserveeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.SimulationTropVaste;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.application.port.ProductionPubliee;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PertesAgregeesVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PortionsServiesVue;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Couche anticorruption vers la production publiée (VF-13, VF-24) : portions servies et portions de mets perdues de chaque mets du
 * site sur la fenêtre, tous repas confondus ; les pertes de denrées n'ont pas de portions et ne comptent pas. Au-delà de la borne du
 * port publié : refus, jamais une lecture tronquée.
 */
@Component
public class PertesMenuAdaptateur implements PertesMenu {

    static final String NATURE_METS = "METS";

    private final ProductionPubliee production;

    public PertesMenuAdaptateur(ProductionPubliee production) {
        this.production = production;
    }

    @Override
    public Map<RecetteId, ProductionObserveeVue> observees(LocataireId locataire, SiteId site, LocalDate du, LocalDate au) {
        ProductionPubliee.Fenetre fenetre = new ProductionPubliee.Fenetre(Set.of(site.valeur()), du, au);
        List<PortionsServiesVue> servies = borner(production.portionsServies(locataire, fenetre));
        List<PertesAgregeesVue> pertes = borner(production.pertes(locataire, fenetre));
        Map<RecetteId, BigDecimal> parServies = new HashMap<>();
        servies.forEach(vue -> parServies.merge(new RecetteId(vue.recetteId()), vue.portions(), BigDecimal::add));
        Map<RecetteId, BigDecimal> parPertes = new HashMap<>();
        pertes.stream().filter(vue -> NATURE_METS.equals(vue.objet().nature()))
                .forEach(vue -> parPertes.merge(new RecetteId(vue.objet().id()), vue.portions(), BigDecimal::add));
        Map<RecetteId, ProductionObserveeVue> observees = new HashMap<>();
        parServies.forEach((recette, portions) -> observees.put(recette, new ProductionObserveeVue(portions,
                parPertes.getOrDefault(recette, BigDecimal.ZERO))));
        parPertes.forEach((recette, portions) -> observees.putIfAbsent(recette, new ProductionObserveeVue(BigDecimal.ZERO, portions)));
        return observees;
    }

    private static <T> List<T> borner(List<T> lus) {
        if (lus.size() > ProductionPubliee.FAITS_MAX) {
            throw new SimulationTropVaste();
        }
        return lus;
    }
}
