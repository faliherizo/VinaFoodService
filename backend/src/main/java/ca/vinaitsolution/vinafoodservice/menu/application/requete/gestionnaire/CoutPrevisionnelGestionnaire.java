package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.CoutPrevisionnelRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutPrevisionnelVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.CalculCoutPrevisionnel;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Coût prévisionnel par convive d'un cycle (VF-08, CA-18, EF-11 ; ADR 0121) : calculé à la lecture des menus (projection, ADR 0003),
 * jamais enregistré. Le site doit être dans la portée de {@code menu.lire} et de {@code cout.lire} ; sinon le cycle n'existe pas
 * pour l'appelant.
 */
public class CoutPrevisionnelGestionnaire {

    private final AccesLectureCycle acces;
    private final CoutsMenu couts;
    private final CalculCoutPrevisionnel calcul;
    private final Horloge horloge;

    public CoutPrevisionnelGestionnaire(AccesLectureCycle acces, CoutsMenu couts, CalculCoutPrevisionnel calcul, Horloge horloge) {
        this.acces = acces;
        this.couts = couts;
        this.calcul = calcul;
        this.horloge = horloge;
    }

    public Optional<CoutPrevisionnelVue> traiter(CoutPrevisionnelRequete requete) {
        LocalDate date = requete.date().orElseGet(horloge::aujourdhui);
        return acces.menus(requete.locataire(), requete.cycle(), List.of(PermissionMenu.LIRE.code(), CoutsPublies.PERMISSION_LECTURE))
                .map(cycle -> chiffrer(requete.locataire(), cycle, date));
    }

    private CoutPrevisionnelVue chiffrer(LocataireId locataire, MenusDuCycleVue cycle, LocalDate date) {
        MenusCycle menus = cycle.menus();
        Map<RecetteId, CoutMets> chiffres = menus.mets().isEmpty() ? Map.of()
                : couts.couts(locataire, cycle.site(), date, menus.mets()).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey,
                        entree -> new CoutMets(entree.getValue().coutParPortion(), entree.getValue().estPartiel())));
        return new CoutPrevisionnelVue(date, calcul.regle(), menus, chiffres, calcul.calculer(menus, chiffres));
    }
}
