package ca.vinaitsolution.vinafoodservice.finance.infrastructure.menu.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.MenusFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.CalculPrevisionnel;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MenusPublies;
import org.springframework.stereotype.Component;

import java.util.List;

/** Couche anticorruption vers le port publié des menus approuvés (module menu) : recettes offertes à chaque repas de la semaine. */
@Component
public class MenusFinanceAdaptateur implements MenusFinance {

    private final MenusPublies menus;

    public MenusFinanceAdaptateur(MenusPublies menus) {
        this.menus = menus;
    }

    @Override
    public List<CalculPrevisionnel.MenuServi> menus(LocataireId locataire, SiteId site, SemaineIso semaine) {
        return menus.menusApprouves(locataire, site.valeur().toString(), semaine.du(), semaine.au()).stream()
                .flatMap(menu -> menu.repas().stream().map(repas -> new CalculPrevisionnel.MenuServi(menu.jour(), repas.typeRepasId(),
                        repas.recettes())))
                .toList();
    }
}
