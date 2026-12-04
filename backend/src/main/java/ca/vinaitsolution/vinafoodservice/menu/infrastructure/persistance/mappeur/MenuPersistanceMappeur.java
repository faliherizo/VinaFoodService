package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleDetailVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.JourneeExceptionVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.JourneeThematiqueId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.NomCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.CycleMenusJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.JourneeExceptionJpa;

import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;

/** Entités JPA ⇄ agrégats et vues du module menu. */
public final class MenuPersistanceMappeur {

    private MenuPersistanceMappeur() {
    }

    public static CycleMenusJpa enregistrement(CycleMenus cycle) {
        CycleMenus.Planification planification = cycle.planification();
        return new CycleMenusJpa(new CycleMenusJpa.Identite(cycle.id().valeur(), cycle.locataire().valeur(), cycle.site().valeur()),
                new CycleMenusJpa.Description(planification.nom().valeur(), planification.duree().jours(), planification.debut(),
                        cycle.etat().name()),
                cycle.exceptions().entrySet().stream().map(exception -> new JourneeExceptionJpa(cycle.locataire().valeur(),
                        exception.getKey(), exception.getValue().valeur())).collect(Collectors.toSet()));
    }

    public static CycleMenus cycle(CycleMenusJpa ligne) {
        Map<Integer, JourneeThematiqueId> exceptions = ligne.exceptions().stream().collect(Collectors.toMap(JourneeExceptionJpa::jour,
                exception -> new JourneeThematiqueId(exception.journeeThematiqueId())));
        return new CycleMenus(new CycleId(ligne.id()), new LocataireId(ligne.locataireId()),
                new CycleMenus.Planification(new SiteId(ligne.siteId()), new NomCycle(ligne.nom()), new DureeCycle(ligne.dureeJours()),
                        ligne.debut()), new CycleMenus.Contenu(EtatCycle.valueOf(ligne.etat()), exceptions));
    }

    public static CycleVue vue(CycleMenusJpa ligne) {
        return new CycleVue(ligne.id(), ligne.siteId(), ligne.nom(), ligne.dureeJours(), ligne.debut(), ligne.etat());
    }

    public static CycleDetailVue detail(CycleMenusJpa ligne) {
        return new CycleDetailVue(vue(ligne), ligne.exceptions().stream()
                .map(exception -> new JourneeExceptionVue(exception.jour(), exception.journeeThematiqueId()))
                .sorted(Comparator.comparingInt(JourneeExceptionVue::jour)).toList());
    }
}
