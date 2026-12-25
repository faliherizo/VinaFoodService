package ca.vinaitsolution.vinafoodservice.menu.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.CalageReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.CalendrierReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ContingentPresentReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.CycleDetailReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.CycleReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.JourCalendrierReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.JourneeExceptionReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.JourneeThematiqueReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.RotationReponse;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CalageVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CalendrierCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleDetailVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleLuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.JourCalendrierVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.JourneeThematiqueVue;

import java.util.Map;
import java.util.OptionalInt;

/** Vues → réponses HTTP ; une valeur facultative absente devient {@code null}. */
public final class MenuMappeur {

    private MenuMappeur() {
    }

    public static PageReponse<CycleReponse> cycles(Page<CycleVue> page) {
        return new PageReponse<>(page.elements().stream().map(MenuMappeur::cycle).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }

    public static CycleDetailReponse detail(CycleLuVue lu) {
        CycleDetailVue vue = lu.detail();
        CycleVue cycle = vue.cycle();
        CycleDetailVue.SuiviVue suivi = vue.suivi();
        return new CycleDetailReponse(cycle.id(), cycle.siteId(), cycle.nom(), cycle.dureeJours(), cycle.debut(), cycle.etat(),
                vue.exceptions().stream().map(exception -> new JourneeExceptionReponse(exception.jour(),
                        exception.journeeThematiqueId())).toList(), vue.version(),
                vue.repas().stream().map(repas -> CompositionMenuMappeur.repas(repas, lu.mets())).toList(),
                CompositionMenuMappeur.validation(vue.validation(), suivi.commentaires(), lu.noms()), lignee(suivi.lignee(), lu.noms()),
                suivi.reglesFigeesLe().orElse(null));
    }

    private static CycleDetailReponse.LigneeReponse lignee(CycleDetailVue.LigneeVue lignee, Map<String, String> noms) {
        return new CycleDetailReponse.LigneeReponse(lignee.numero(), lignee.precedente().orElse(null), lignee.creeePar().orElse(null),
                lignee.creeePar().map(noms::get).orElse(null), lignee.creeeLe().orElse(null), lignee.suivante().orElse(null));
    }

    public static JourneeThematiqueReponse journee(JourneeThematiqueVue vue) {
        return new JourneeThematiqueReponse(vue.id(), vue.code(), vue.libelles(), vue.estEnVigueur());
    }

    public static CalageReponse calage(CalageVue vue) {
        return new CalageReponse(entier(vue.sejourLePlusLong()), entier(vue.dureeProposee()), vue.cedules().stream()
                .map(cedule -> new RotationReponse(cedule.contingentId(), cedule.nom(), cedule.joursPresents(), cedule.joursAbsents()))
                .toList(), vue.regle());
    }

    public static CalendrierReponse calendrier(CalendrierCycleVue vue) {
        return new CalendrierReponse(vue.jours().stream().map(MenuMappeur::jour).toList());
    }

    private static CycleReponse cycle(CycleVue vue) {
        return new CycleReponse(vue.id(), vue.siteId(), vue.nom(), vue.dureeJours(), vue.debut(), vue.etat(), vue.numeroVersion());
    }

    private static JourCalendrierReponse jour(JourCalendrierVue vue) {
        return new JourCalendrierReponse(vue.date(), entier(vue.jourCycle()), vue.journeeThematiqueId().orElse(null),
                vue.contingents().stream().map(present -> new ContingentPresentReponse(present.id(), present.nom(), present.effectif()))
                        .toList(), vue.effectifPrevu());
    }

    private static Integer entier(OptionalInt valeur) {
        return valeur.isPresent() ? valeur.getAsInt() : null;
    }
}
