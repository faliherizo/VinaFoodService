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

    /**
     * Ce que le calcul lit des autres modules : coûts, types de plat des mets et popularité prévue. Classe et non record : les
     * accesseurs d'un record sont publics, et une lecture publique d'un gestionnaire de requête doit être bornée (ADR 0050).
     */
    public static final class Sources {

        private final CoutsMenu couts;
        private final MetsMenu mets;
        private final PopularitesDuCycle popularites;

        public Sources(CoutsMenu couts, MetsMenu mets, PopularitesDuCycle popularites) {
            this.couts = Objects.requireNonNull(couts, "couts");
            this.mets = Objects.requireNonNull(mets, "mets");
            this.popularites = Objects.requireNonNull(popularites, "popularites");
        }
    }

    /** Stratégie retenue par le tenant et stratégies offertes par le logiciel (classe et non record, comme {@link Sources}). */
    public static final class Strategies {

        private final ParametresCoutLecture parametres;
        private final RegistreCoutConvive registre;

        public Strategies(ParametresCoutLecture parametres, RegistreCoutConvive registre) {
            this.parametres = Objects.requireNonNull(parametres, "parametres");
            this.registre = Objects.requireNonNull(registre, "registre");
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
        String retenue = strategies.parametres.parametres(locataire).strategie();
        PolitiqueCoutConvive politique = strategies.registre.appliquee(retenue);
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
        Map<MetsServi, CoutMets> couts = new HashMap<>();
        Set<MetsServi> nonPrevues = new HashSet<>();
        Lecture lecture = new Lecture(locataire, cycle, date);
        chiffrerPrevus(lecture, servis, couts);
        chiffrerVariantes(lecture, servis, new Lus(couts, nonPrevues));
        return new CoutPrevisionnelVue.Chiffres(couts, nonPrevues);
    }

    /** Tenant, cycle et date d'une lecture du coût. */
    private static final class Lecture {

        private final LocataireId locataire;
        private final MenusDuCycleVue cycle;
        private final LocalDate date;

        private Lecture(LocataireId locataire, MenusDuCycleVue cycle, LocalDate date) {
            this.locataire = locataire;
            this.cycle = cycle;
            this.date = date;
        }
    }

    private void chiffrerPrevus(Lecture lecture, Set<MetsServi> servis, Map<MetsServi, CoutMets> couts) {
        Set<RecetteId> prevus = servis.stream().filter(servi -> servi.variante().estPrevue()).map(MetsServi::recette)
                .collect(Collectors.toSet());
        if (!prevus.isEmpty()) {
            sources.couts.couts(lecture.locataire, lecture.cycle.site(), lecture.date, prevus).forEach((recette, cout) -> couts.put(MetsServi.prevu(recette),
                    new CoutMets(cout.coutParPortion(), cout.estPartiel())));
        }
    }

    /** Coûts et variantes non prévues en cours de lecture (mutables). */
    private static final class Lus {

        private final Map<MetsServi, CoutMets> couts;
        private final Set<MetsServi> nonPrevues;

        private Lus(Map<MetsServi, CoutMets> couts, Set<MetsServi> nonPrevues) {
            this.couts = couts;
            this.nonPrevues = nonPrevues;
        }
    }

    /** Ajoute aux chiffres lus le coût des mets servis en variante et ceux que la version active ne prévoit plus. */
    private void chiffrerVariantes(Lecture lecture, Set<MetsServi> servis, Lus chiffres) {
        Set<MetsServi> enVariante = servis.stream().filter(servi -> !servi.variante().estPrevue()).collect(Collectors.toSet());
        if (enVariante.isEmpty()) {
            return;
        }
        sources.couts.variantes(lecture.locataire, lecture.cycle.site(), lecture.date, enVariante).forEach((servi, lu) -> {
            lu.cout().ifPresent(cout -> chiffres.couts.put(servi, new CoutMets(cout.coutParPortion(), cout.estPartiel())));
            if (lu.etat() == CoutVarianteVue.Etat.NON_PREVUE) {
                chiffres.nonPrevues.add(servi);
            }
        });
    }

    /** Types de plat des mets et parts prévues par type des repas dont la popularité est estimée (fractions de 0 à 1). */
    private CalculCoutPrevisionnel.Donnees popularite(LocataireId locataire, MenusDuCycleVue cycle, LocalDate date,
                                                     CoutPrevisionnelVue.Chiffres chiffres) {
        Map<RecetteId, TypePlatId> types = cycle.menus().mets().isEmpty() ? Map.of()
                : Controles.types(sources.mets.actifs(locataire, cycle.menus().mets()));
        Map<RepasDuCycle, Map<TypePlatId, BigDecimal>> parts = new HashMap<>();
        for (PopulariteRepasVue lue : sources.popularites.lire(locataire, cycle, date, types)) {
            if (lue.estimation().estimee() && !lue.parts().isEmpty()) {
                Map<TypePlatId, BigDecimal> fractions = new HashMap<>();
                lue.parts().forEach((type, pourcentage) -> fractions.put(type, pourcentage.divide(CENT, MathContext.DECIMAL128)));
                parts.put(lue.repas(), fractions);
            }
        }
        return new CalculCoutPrevisionnel.Donnees(chiffres.couts(), types, parts);
    }
}
