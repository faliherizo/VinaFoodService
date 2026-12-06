package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ContexteRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsConnu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Recommandations;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDate;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Optimisation des ingrédients communs (EF-49), gloutonne et bornée (ADR 0143) : pour chaque mets typé d'un repas ordinaire de
 * l'horizon, le candidat du même type de plat (au plus {@code candidatsParType}, lus du bottin) qui réduit le plus le nombre de
 * denrées distinctes du cycle — moins de denrées entamées, moins de pertes — et que les règles actives admettent. Une proposition par
 * mets au plus ; chacune est indépendante des autres et se juge sur le cycle tel qu'il est.
 */
public final class PolitiqueIngredientsCommuns implements PolitiqueRecommandation {

    public static final CodeRecommandation CODE = new CodeRecommandation("ingredients-communs");

    @Override
    public CodeRecommandation code() {
        return CODE;
    }

    @Override
    public boolean exigeCandidatsDuBottin() {
        return true;
    }

    @Override
    public Recommandations recommander(ContexteRecommandation contexte) {
        Map<UUID, Integer> usages = usages(contexte);
        List<Proposition> propositions = new ArrayList<>();
        Set<RepasDuCycle> vus = new HashSet<>();
        contexte.repasOrdinaires().stream().filter(repas -> vus.add(repas.repas())).forEach(repas ->
                contexte.menus().choix(repas.repas()).forEach(mets -> contexte.type(mets)
                        .flatMap(type -> meilleur(contexte, usages, new Cible(repas, mets, type)))
                        .ifPresent(propositions::add)));
        return new Recommandations(Recommandations.meilleures(propositions), List.of(),
                List.of(new Facteur("evenements", Long.toString(contexte.evenements())),
                        new Facteur("denreesAvant", Integer.toString(usages.size()))));
    }

    /** Mets remplaçable d'un repas, et son type de plat. */
    private record Cible(RepasDate repas, RecetteId mets, TypePlatId type) {
    }

    private static Optional<Proposition> meilleur(ContexteRecommandation contexte, Map<UUID, Integer> usages, Cible cible) {
        List<RecetteId> choix = contexte.menus().choix(cible.repas().repas());
        Set<UUID> retirees = denrees(contexte, cible.mets());
        return contexte.candidats().getOrDefault(cible.type(), List.of()).stream()
                .filter(candidat -> !choix.contains(candidat) && contexte.mets().containsKey(candidat))
                .map(candidat -> proposer(usages, cible, retirees, contexte.mets().get(candidat)))
                .filter(proposition -> proposition.gain().signum() > 0)
                .sorted(Comparator.comparing(Proposition::gain).reversed().thenComparing(Proposition::cle))
                .filter(proposition -> contexte.admission().admet(proposition.appliquer(contexte.menus()))).findFirst();
    }

    private static Proposition proposer(Map<UUID, Integer> usages, Cible cible, Set<UUID> retirees, MetsConnu candidat) {
        long perdues = retirees.stream().filter(denree -> usages.get(denree) == 1 && !candidat.denrees().contains(denree)).count();
        long nouvelles = candidat.denrees().stream().filter(denree -> !usages.containsKey(denree)).count();
        long partagees = candidat.denrees().stream()
                .filter(denree -> usages.getOrDefault(denree, 0) - (retirees.contains(denree) ? 1 : 0) > 0).count();
        long apres = usages.size() - perdues + nouvelles;
        return new Proposition(CODE, cible.repas(), Optional.of(cible.mets()), candidat.id(), Optional.empty(),
                BigDecimal.valueOf(usages.size() - apres), List.of(new Facteur("denreesAvant", Integer.toString(usages.size())),
                new Facteur("denreesApres", Long.toString(apres)), new Facteur("denreesPartagees", Long.toString(partagees)),
                REGLES_RESPECTEES));
    }

    /** Nombre de mets servis du cycle (un par repas où il paraît) qui utilisent chaque denrée. */
    private static Map<UUID, Integer> usages(ContexteRecommandation contexte) {
        Map<UUID, Integer> usages = new HashMap<>();
        MenusCycle menus = contexte.menus();
        menus.repas().values().forEach(choix -> choix.forEach(mets -> denrees(contexte, mets)
                .forEach(denree -> usages.merge(denree, 1, Integer::sum))));
        return usages;
    }

    private static Set<UUID> denrees(ContexteRecommandation contexte, RecetteId mets) {
        return Optional.ofNullable(contexte.mets().get(mets)).map(MetsConnu::denrees).orElse(Set.of());
    }
}
