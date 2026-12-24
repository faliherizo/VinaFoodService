package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ParametresCoutLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.CoutPrevisionnelRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Controles;
import ca.vinaitsolution.vinafoodservice.menu.application.service.PopularitesDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutPrevisionnelVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutVarianteVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PopulariteRepasVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.CalculCoutPrevisionnel;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsServi;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Coût prévisionnel par convive d'un cycle (VF-08, CA-18, EF-11 ; ADR 0121, 0204) : calculé à la lecture des menus (projection, ADR
 * 0003), jamais enregistré. Chaque mets est chiffré tel qu'il est servi — composition prévue ou variante (VF-89) — et le coût par
 * convive suit la stratégie retenue par le tenant ; la popularité n'est lue que si cette stratégie la lit. Le site doit être dans la
 * portée de {@code menu.lire} et de {@code cout.lire} ; sinon le cycle n'existe pas pour l'appelant.
 */
public class CoutPrevisionnelGestionnaire {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    private final AccesLectureCycle acces;
    private final Sources sources;
    private final Strategies strategies;
    private final Horloge horloge;

    /** Ce que le calcul lit des autres modules : coûts, types de plat des mets et popularité prévue. */
    public record Sources(CoutsMenu couts, MetsMenu mets, PopularitesDuCycle popularites) {

        public Sources {
            Objects.requireNonNull(couts, "couts");
            Objects.requireNonNull(mets, "mets");
            Objects.requireNonNull(popularites, "popularites");
        }
    }

    /** Stratégie retenue par le tenant et stratégies offertes par le logiciel. */
    public record Strategies(ParametresCoutLecture parametres, RegistreCoutConvive registre) {

        public Strategies {
            Objects.requireNonNull(parametres, "parametres");
            Objects.requireNonNull(registre, "registre");
        }
    }

    public CoutPrevisionnelGestionnaire(AccesLectureCycle acces, Sources sources, Strategies strategies, Horloge horloge) {
        this.acces = acces;
        this.sources = sources;
        this.strategies = strategies;
        this.horloge = horloge;
    }

    public Optional<CoutPrevisionnelVue> traiter(CoutPrevisionnelRequete requete) {
        LocalDate date = requete.date().orElseGet(horloge::aujourdhui);
        return acces.menus(requete.locataire(), requete.cycle(), List.of(PermissionMenu.LIRE.code(), CoutsPublies.PERMISSION_LECTURE))
                .map(cycle -> chiffrer(requete.locataire(), cycle, date));
    }

    private CoutPrevisionnelVue chiffrer(LocataireId locataire, MenusDuCycleVue cycle, LocalDate date) {
        String retenue = strategies.parametres().parametres(locataire).strategie();
        PolitiqueCoutConvive politique = strategies.registre().appliquee(retenue);
        MenusCycle menus = cycle.menus();
        CoutPrevisionnelVue.Chiffres chiffres = chiffres(locataire, cycle, date);
        CalculCoutPrevisionnel.Donnees donnees = politique.litPopularite() ? popularite(locataire, cycle, date, chiffres)
                : CalculCoutPrevisionnel.Donnees.couts(chiffres.couts());
        return new CoutPrevisionnelVue(date, new CoutPrevisionnelVue.Strategie(retenue, politique.code()), menus, chiffres,
                new CalculCoutPrevisionnel(politique).calculer(menus, donnees));
    }

    /** Mets servis selon leur composition prévue (une demande), puis mets servis en variante (une demande) ; aucun si aucun. */
    private CoutPrevisionnelVue.Chiffres chiffres(LocataireId locataire, MenusDuCycleVue cycle, LocalDate date) {
        Set<MetsServi> servis = cycle.menus().metsServis();
        Set<RecetteId> prevus = servis.stream().filter(servi -> servi.variante().estPrevue()).map(MetsServi::recette)
                .collect(Collectors.toSet());
        Set<MetsServi> enVariante = servis.stream().filter(servi -> !servi.variante().estPrevue()).collect(Collectors.toSet());
        Map<MetsServi, CoutMets> couts = new HashMap<>();
        if (!prevus.isEmpty()) {
            sources.couts().couts(locataire, cycle.site(), date, prevus).forEach((recette, cout) -> couts.put(MetsServi.prevu(recette),
                    new CoutMets(cout.coutParPortion(), cout.estPartiel())));
        }
        Set<MetsServi> nonPrevues = new HashSet<>();
        if (enVariante.isEmpty()) {
            return new CoutPrevisionnelVue.Chiffres(couts, nonPrevues);
        }
        sources.couts().variantes(locataire, cycle.site(), date, enVariante).forEach((servi, lu) -> {
            lu.cout().ifPresent(cout -> couts.put(servi, new CoutMets(cout.coutParPortion(), cout.estPartiel())));
            if (lu.etat() == CoutVarianteVue.Etat.NON_PREVUE) {
                nonPrevues.add(servi);
            }
        });
        return new CoutPrevisionnelVue.Chiffres(couts, nonPrevues);
    }

    /** Types de plat des mets et parts prévues par type des repas dont la popularité est estimée (fractions de 0 à 1). */
    private CalculCoutPrevisionnel.Donnees popularite(LocataireId locataire, MenusDuCycleVue cycle, LocalDate date,
                                                     CoutPrevisionnelVue.Chiffres chiffres) {
        Map<RecetteId, TypePlatId> types = cycle.menus().mets().isEmpty() ? Map.of()
                : Controles.types(sources.mets().actifs(locataire, cycle.menus().mets()));
        Map<RepasDuCycle, Map<TypePlatId, BigDecimal>> parts = new HashMap<>();
        for (PopulariteRepasVue lue : sources.popularites().lire(locataire, cycle, date, types)) {
            if (lue.estimation().estimee() && !lue.parts().isEmpty()) {
                Map<TypePlatId, BigDecimal> fractions = new HashMap<>();
                lue.parts().forEach((type, pourcentage) -> fractions.put(type, pourcentage.divide(CENT, MathContext.DECIMAL128)));
                parts.put(lue.repas(), fractions);
            }
        }
        return new CalculCoutPrevisionnel.Donnees(chiffres.couts(), types, parts);
    }
}
