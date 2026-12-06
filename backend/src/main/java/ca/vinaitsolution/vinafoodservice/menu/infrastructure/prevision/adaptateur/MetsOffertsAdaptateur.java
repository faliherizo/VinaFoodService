package ca.vinaitsolution.vinafoodservice.menu.infrastructure.prevision.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MenusPublies;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenuPublieVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsOfferts;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Implémente pour la prévision (VF-18, ADR 0138) le port {@link MetsOfferts} qu'elle définit : les recettes du repas au menu
 * approuvé qui sert ce jour, lues par le port publié du menu. Le menu dépend déjà de la prévision : l'inversion évite le cycle.
 */
@Component
public class MetsOffertsAdaptateur implements MetsOfferts {

    private final MenusPublies menus;

    public MetsOffertsAdaptateur(MenusPublies menus) {
        this.menus = menus;
    }

    @Override
    public List<UUID> offerts(LocataireId locataire, Repas repas) {
        return menus.menusApprouves(locataire, repas.site().toString(), repas.jour(), repas.jour()).stream()
                .flatMap(menu -> menu.repas().stream()).filter(servi -> servi.typeRepasId().equals(repas.typeRepas()))
                .map(MenuPublieVue.Repas::recettes).flatMap(List::stream).distinct().toList();
    }
}
