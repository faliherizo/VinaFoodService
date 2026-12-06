package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.menu.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.MenusApprouves;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MenuDuJour;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RepasPrevu;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MenusPublies;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenuPublieVue;
import org.springframework.stereotype.Component;

import java.util.List;

/** Menus approuvés vus de l'approvisionnement : le port publié du module menu (VF-08), traduit en valeurs du domaine. */
@Component
public class MenusApprouvesAdaptateur implements MenusApprouves {

    private final MenusPublies menus;

    public MenusApprouvesAdaptateur(MenusPublies menus) {
        this.menus = menus;
    }

    @Override
    public List<MenuDuJour> menus(LocataireId locataire, SiteId site, PeriodeBesoins periode) {
        return menus.menusApprouves(locataire, site.valeur().toString(), periode.du(), periode.au()).stream()
                .map(MenusApprouvesAdaptateur::menu).toList();
    }

    private static MenuDuJour menu(MenuPublieVue menu) {
        return new MenuDuJour(menu.jour(), menu.repas().stream().map(repas -> new RepasPrevu(new TypeRepasId(repas.typeRepasId()),
                repas.recettes().stream().map(RecetteId::new).toList())).toList());
    }
}
