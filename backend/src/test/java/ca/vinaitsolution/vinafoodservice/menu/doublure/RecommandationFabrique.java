package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Admission;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ContexteRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsConnu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ServiceObserve;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SurplusAReemployer;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Mets, surplus et contextes fictifs des recommandations (VF-19). */
public final class RecommandationFabrique {

    /** Premier jour des cycles d'essai, et premier jour de l'horizon par défaut. */
    public static final LocalDate DEBUT = LocalDate.of(2026, 12, 7);

    private RecommandationFabrique() {
    }

    public static MetsConnu mets(RecetteId id, TypePlatId type, UUID... denrees) {
        return new MetsConnu(id, Optional.of(type), Set.of(denrees));
    }

    public static MetsConnu nonType(RecetteId id) {
        return new MetsConnu(id, Optional.empty(), Set.of());
    }

    public static SurplusAReemployer surplus(RecetteId recette, LocalDate jour, LocalDate limite) {
        return new SurplusAReemployer(UUID.randomUUID(), recette, new BigDecimal("12.000"), jour, limite);
    }

    public static Contexte contexte(MenusCycle menus) {
        return new Contexte(menus);
    }

    /** Contexte en construction : horizon de 7 jours dès {@link #DEBUT}, tout admis, rien d'autre par défaut. */
    public static final class Contexte {

        private final MenusCycle menus;
        private Horizon horizon = new Horizon(DEBUT, 7);
        private final Map<RecetteId, MetsConnu> mets = new HashMap<>();
        private final Map<TypePlatId, List<RecetteId>> candidats = new HashMap<>();
        private final List<SurplusAReemployer> surplus = new ArrayList<>();
        private final List<ServiceObserve> historique = new ArrayList<>();
        private Admission admission = Admission.TOUT;

        private Contexte(MenusCycle menus) {
            this.menus = menus;
        }

        public Contexte horizon(LocalDate du, int jours) {
            horizon = new Horizon(du, jours);
            return this;
        }

        public Contexte mets(MetsConnu... connus) {
            Arrays.stream(connus).forEach(connu -> mets.put(connu.id(), connu));
            return this;
        }

        public Contexte candidats(TypePlatId type, RecetteId... recettes) {
            candidats.put(type, List.of(recettes));
            return this;
        }

        public Contexte surplus(SurplusAReemployer... lus) {
            surplus.addAll(List.of(lus));
            return this;
        }

        public Contexte historique(List<ServiceObserve> observes) {
            historique.addAll(observes);
            return this;
        }

        public Contexte admission(Admission regles) {
            admission = regles;
            return this;
        }

        public ContexteRecommandation construire() {
            return new ContexteRecommandation(menus, DEBUT, horizon, mets, candidats, surplus, historique, admission);
        }
    }
}
