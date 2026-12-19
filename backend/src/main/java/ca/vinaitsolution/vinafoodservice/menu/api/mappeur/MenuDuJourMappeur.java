package ca.vinaitsolution.vinafoodservice.menu.api.mappeur;

import ca.vinaitsolution.vinafoodservice.menu.api.dto.MenuDuJourReponse;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenuDuJourVue;

import java.util.List;
import java.util.Optional;

/** Vue du menu du jour → réponse de l'API (VF-42). */
public final class MenuDuJourMappeur {

    private MenuDuJourMappeur() {
    }

    public static MenuDuJourReponse menu(MenuDuJourVue vue) {
        List<MenuDuJourReponse.SiteDuJourReponse> sites = vue.sites().stream().map(MenuDuJourMappeur::site).toList();
        Optional<MenuDuJourVue.Lecture> lecture = vue.lecture();
        Optional<MenuDuJourVue.Jours> jours = lecture.map(MenuDuJourVue.Lecture::jours);
        return new MenuDuJourReponse(lecture.map(lue -> site(lue.site())).orElse(null), sites,
                jours.map(MenuDuJourVue.Jours::jour).orElse(null), jours.map(MenuDuJourVue.Jours::aujourdhui).orElse(null),
                jours.flatMap(MenuDuJourVue.Jours::precedent).orElse(null), jours.flatMap(MenuDuJourVue.Jours::suivant).orElse(null),
                lecture.map(MenuDuJourVue.Lecture::publie).orElse(false),
                lecture.map(lue -> lue.repas().stream().map(MenuDuJourMappeur::repas).toList()).orElse(List.of()));
    }

    private static MenuDuJourReponse.SiteDuJourReponse site(MenuDuJourVue.SiteLu site) {
        return new MenuDuJourReponse.SiteDuJourReponse(site.id(), site.nom());
    }

    private static MenuDuJourReponse.RepasDuJourReponse repas(MenuDuJourVue.RepasDuJour repas) {
        return new MenuDuJourReponse.RepasDuJourReponse(repas.typeRepasId(), repas.libelles(), repas.mets().stream()
                .map(mets -> new MenuDuJourReponse.MetsDuJourReponse(mets.recetteId(), mets.nom(), mets.typePlat()
                        .map(type -> new MenuDuJourReponse.TypePlatDuJourReponse(type.id(), type.libelles())).orElse(null),
                        mets.allergenes().stream().map(allergene -> new MenuDuJourReponse.AllergeneDuJourReponse(allergene.id(),
                                allergene.libelles(), allergene.presence())).toList())).toList());
    }
}
