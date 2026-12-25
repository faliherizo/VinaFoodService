package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReglesLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleFigee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ReglesFigees;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeSiteId;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Règles qui contrôlent un cycle (VF-90 ; ADR 0119, 0205) : celles figées à son approbation s'il en a, sinon les règles actives du
 * tenant dont la portée vise le type de son site (une règle sans portée vaut pour tous les sites). Le type du site n'est demandé au
 * module organisation que si une règle active a une portée.
 */
public record ReglesApplicables(ReglesLecture regles, SitesMenu sites) {

    public ReglesApplicables {
        Objects.requireNonNull(regles, "regles");
        Objects.requireNonNull(sites, "sites");
    }

    /** Règles actives qui visent ce site, avec leur version courante : celles qu'une approbation fige. */
    public List<RegleFigee> auSite(LocataireId locataire, SiteId site) {
        List<RegleFigee> actives = regles.enVigueur(locataire);
        if (actives.stream().allMatch(figee -> figee.regle().portee().isEmpty())) {
            return actives;
        }
        Optional<TypeSiteId> type = sites.typeSite(locataire, site);
        return actives.stream().filter(figee -> figee.regle().vise(type)).toList();
    }

    /** Règles appliquées au contrôle de ce cycle : figées s'il a été approuvé avec elles, sinon celles de son site. */
    public List<RegleAppliquee> pour(LocataireId locataire, MenusDuCycleVue cycle) {
        return cycle.reglesFigees().map(ReglesFigees::appliquees)
                .orElseGet(() -> auSite(locataire, cycle.site()).stream().map(RegleFigee::regle).toList());
    }
}
