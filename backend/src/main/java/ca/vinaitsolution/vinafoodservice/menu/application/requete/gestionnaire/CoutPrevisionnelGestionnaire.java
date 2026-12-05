package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.CoutPrevisionnelRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutPrevisionnelVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.CalculCoutPrevisionnel;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Coût prévisionnel par convive d'un cycle (VF-08, CA-18, EF-11 ; ADR 0121) : calculé à la lecture, jamais enregistré. Le site doit
 * être dans la portée de {@code menu.lire} et de {@code cout.lire} ; sinon le cycle n'existe pas pour l'appelant.
 */
public class CoutPrevisionnelGestionnaire {

    private final AccesCycle acces;
    private final CoutsMenu couts;
    private final CalculCoutPrevisionnel calcul;
    private final Horloge horloge;

    public CoutPrevisionnelGestionnaire(AccesCycle acces, CoutsMenu couts, CalculCoutPrevisionnel calcul, Horloge horloge) {
        this.acces = acces;
        this.couts = couts;
        this.calcul = calcul;
        this.horloge = horloge;
    }

    public Optional<CoutPrevisionnelVue> traiter(CoutPrevisionnelRequete requete) {
        LocalDate date = requete.date().orElseGet(horloge::aujourdhui);
        return acces.lire(requete.locataire(), requete.cycle(), PermissionMenu.LIRE)
                .filter(cycle -> acces.portee().autorise(CoutsMenu.PERMISSION_COUTS, cycle.site().valeur().toString()))
                .map(cycle -> chiffrer(cycle, date));
    }

    private CoutPrevisionnelVue chiffrer(CycleMenus cycle, LocalDate date) {
        MenusCycle menus = cycle.menus();
        Map<RecetteId, CoutMets> chiffres = menus.mets().isEmpty() ? Map.of()
                : couts.couts(cycle.locataire(), cycle.site(), date, menus.mets()).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey,
                        entree -> new CoutMets(entree.getValue().coutParPortion(), entree.getValue().estPartiel())));
        return new CoutPrevisionnelVue(date, calcul.regle(), menus, chiffres, calcul.calculer(menus, chiffres));
    }
}
