package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.DecisionsRecommandationLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.UniteDeTravailMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.DecisionRecommandationVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.DecisionRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PropositionPerimee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.DecisionRecommandationRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Décisions sur les recommandations en mémoire, et unité de travail immédiate (doublure, même contrat que PostgreSQL). */
public final class DecisionsRecommandationMemoire implements DecisionRecommandationRepository, DecisionsRecommandationLecture,
        UniteDeTravailMenu {

    private static final Comparator<DecisionRecommandation> RECENTES = Comparator
            .comparing((DecisionRecommandation decision) -> decision.verdict().acte().le()).reversed()
            .thenComparing(decision -> decision.id().valeur().toString());

    private final List<DecisionRecommandation> decisions = new ArrayList<>();
    private int unites;

    public int unites() {
        return unites;
    }

    @Override
    public void ajouter(DecisionRecommandation decision) {
        if (decisions.stream().anyMatch(existante -> existante.locataire().equals(decision.locataire())
                && existante.cycle().equals(decision.cycle()) && existante.proposition().cle().equals(decision.proposition().cle()))) {
            throw new PropositionPerimee();
        }
        decisions.add(decision);
    }

    @Override
    public Page<DecisionRecommandationVue> decisions(LocataireId locataire, CycleId cycle, Pagination pagination) {
        List<DecisionRecommandationVue> retenues = decisions.stream()
                .filter(decision -> decision.locataire().equals(locataire) && decision.cycle().equals(cycle)).sorted(RECENTES)
                .map(DecisionsRecommandationMemoire::vue).toList();
        return new Page<>(retenues.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), retenues.size());
    }

    @Override
    public Set<String> cles(LocataireId locataire, CycleId cycle) {
        return decisions.stream().filter(decision -> decision.locataire().equals(locataire) && decision.cycle().equals(cycle))
                .map(decision -> decision.proposition().cle()).collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public Map<UUID, DecisionRecommandationVue> reemplois(LocataireId locataire, Set<UUID> surplus) {
        Map<UUID, DecisionRecommandationVue> dernieres = new HashMap<>();
        decisions.stream().filter(decision -> decision.locataire().equals(locataire)
                        && decision.proposition().surplus().filter(surplus::contains).isPresent()).sorted(RECENTES)
                .forEach(decision -> dernieres.putIfAbsent(decision.proposition().surplus().orElseThrow(), vue(decision)));
        return Map.copyOf(dernieres);
    }

    @Override
    public <T> T executer(Supplier<T> travail) {
        unites++;
        return travail.get();
    }

    private static DecisionRecommandationVue vue(DecisionRecommandation decision) {
        return new DecisionRecommandationVue(decision.id().valeur(), decision.proposition().strategie().valeur(),
                decision.verdict().decision().name(), new DecisionRecommandationVue.Repas(decision.proposition().repas().repas().jour(),
                decision.proposition().repas().repas().typeRepas().valeur(), decision.proposition().repas().date()),
                new DecisionRecommandationVue.Mets(decision.proposition().remplace().map(RecetteId::valeur), decision.noms().remplace(),
                        decision.proposition().propose().valeur(), decision.noms().propose(), decision.proposition().surplus()),
                decision.verdict().motif().map(Motif::valeur), decision.proposition().facteurs(),
                new DecisionRecommandationVue.Trace(decision.versionCycle(), decision.verdict().acte().par().sujet(),
                        decision.verdict().acte().le()));
    }

    /** Décisions retenues, pour les essais qui inspectent leur contenu. */
    public Optional<DecisionRecommandation> derniere() {
        return decisions.stream().reduce((premiere, seconde) -> seconde);
    }
}
