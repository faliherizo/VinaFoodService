package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsChiffreVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioResumeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SimulationVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.BesoinDenree;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EffetVariation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Indicateur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RemplacementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPart;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPresences;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPrix;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Publication d'une simulation (VF-20 ; ADR 0104, 0151) : indicateurs avec l'effet de chaque variation, mets et denrées triés par
 * nom, variations appliquées. Les indicateurs en montant ne sont publiés qu'à qui peut lire les coûts du site.
 */
final class PublicationSimulation {

    private PublicationSimulation() {
    }

    /** Demande, lecture, résultat et facteurs d'ensemble d'une simulation calculée. */
    record Publiee(Simulateur.Demande demande, Simulateur.Lecture lue, ResultatSimulation resultat, List<Facteur> facteurs,
                   List<SimulationVue.ContingentSimule> contingents) {
    }

    static SimulationVue vue(Publiee publiee, Instant calculeLe, Optional<ScenarioResumeVue> scenario) {
        ResultatSimulation resultat = publiee.resultat();
        boolean visibles = publiee.lue().montantsVisibles();
        return new SimulationVue(new SimulationVue.Contexte(cycle(publiee), publiee.demande().periode(), calculeLe, visibles,
                new SimulationVue.Partiels(resultat.reference().partiel().cout(), resultat.scenario().partiel().cout(),
                        resultat.reference().partiel().achats(), resultat.scenario().partiel().achats()), scenario),
                indicateurs(resultat, visibles), mets(resultat, publiee.lue().mets()), denrees(resultat, publiee.lue().mets()),
                resultat.effets().stream().map(PublicationSimulation::variation).toList(), publiee.facteurs(), publiee.contingents());
    }

    private static SimulationVue.CycleSimule cycle(Publiee publiee) {
        String etat = publiee.demande().cycle().cycle().etat();
        return new SimulationVue.CycleSimule(publiee.demande().cycle().cycle().id(), publiee.demande().cycle().version(), etat,
                EtatCycle.valueOf(etat).estModifiable());
    }

    private static List<SimulationVue.IndicateurSimule> indicateurs(ResultatSimulation resultat, boolean visibles) {
        return Arrays.stream(Indicateur.values()).filter(indicateur -> visibles || !indicateur.estMonetaire())
                .map(indicateur -> new SimulationVue.IndicateurSimule(indicateur.name(), resultat.reference().valeur(indicateur),
                        resultat.scenario().valeur(indicateur), resultat.ecart(indicateur), resultat.effets().stream()
                        .map(effet -> new SimulationVue.EffetSimule(effet.rang(), effet.variation().nature(),
                                effet.effets().get(indicateur))).toList()))
                .toList();
    }

    private static List<SimulationVue.MetsSimule> mets(ResultatSimulation resultat, Map<RecetteId, MetsChiffreVue> chiffres) {
        Set<RecetteId> tous = new HashSet<>(resultat.reference().portions().keySet());
        tous.addAll(resultat.scenario().portions().keySet());
        return tous.stream().map(recette -> new SimulationVue.MetsSimule(recette.valeur(), Optional.ofNullable(chiffres.get(recette))
                        .map(MetsChiffreVue::nom), resultat.reference().portions().getOrDefault(recette, Indicateur.PORTIONS.arrondir(BigDecimal.ZERO)),
                        resultat.scenario().portions().getOrDefault(recette, Indicateur.PORTIONS.arrondir(BigDecimal.ZERO))))
                .sorted(Comparator.comparing((SimulationVue.MetsSimule simule) -> simule.nom().orElse(""))
                        .thenComparing(simule -> simule.recetteId().toString()))
                .toList();
    }

    private static List<SimulationVue.DenreeSimulee> denrees(ResultatSimulation resultat, Map<RecetteId, MetsChiffreVue> chiffres) {
        Map<UUID, MetsChiffreVue.Ingredient> connues = new HashMap<>();
        chiffres.values().forEach(mets -> mets.ingredients().forEach(ingredient -> connues.putIfAbsent(ingredient.denreeId(), ingredient)));
        Set<UUID> toutes = new HashSet<>(resultat.reference().denrees().keySet());
        toutes.addAll(resultat.scenario().denrees().keySet());
        return toutes.stream().map(denree -> {
            BesoinDenree reference = resultat.reference().denrees().getOrDefault(denree, aucun(resultat, denree));
            BesoinDenree scenario = resultat.scenario().denrees().getOrDefault(denree, aucun(resultat, denree));
            MetsChiffreVue.Ingredient ingredient = connues.get(denree);
            return new SimulationVue.DenreeSimulee(denree, ingredient.nom(), ingredient.unitePrincipaleId(), reference.stock(),
                    new SimulationVue.Besoins(reference.besoin(), reference.achat()),
                    new SimulationVue.Besoins(scenario.besoin(), scenario.achat()));
        }).sorted(Comparator.comparing((SimulationVue.DenreeSimulee simulee) -> simulee.nom().orElse(""))
                .thenComparing(simulee -> simulee.denreeId().toString())).toList();
    }

    /** Une denrée absente d'un bilan : aucun besoin, le stock lu dans l'autre. */
    private static BesoinDenree aucun(ResultatSimulation resultat, UUID denree) {
        BesoinDenree autre = Optional.ofNullable(resultat.reference().denrees().get(denree)).orElseGet(() -> resultat.scenario().denrees()
                .get(denree));
        return BesoinDenree.de(BigDecimal.ZERO, autre.stock());
    }

    private static SimulationVue.VariationSimulee variation(EffetVariation effet) {
        return new SimulationVue.VariationSimulee(effet.rang(), effet.variation().nature(), effet.repasTouches(),
                parametres(effet.variation()));
    }

    static SimulationVue.ParametresVariation parametres(Variation variation) {
        return switch (variation) {
            case RemplacementMets remplacement -> new SimulationVue.ParametresVariation(remplacement.repas().map(RepasDuCycle::jour),
                    remplacement.repas().map(repas -> repas.typeRepas().valeur()), Optional.of(remplacement.remplace().valeur()),
                    Optional.of(remplacement.propose().valeur()), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                    Optional.empty());
            case VariationPresences presences -> new SimulationVue.ParametresVariation(Optional.empty(), Optional.empty(), Optional.empty(),
                    Optional.empty(), Optional.of(presences.mode().name()), Optional.of(presences.valeur()), presences.contingent(),
                    Optional.empty(), Optional.empty());
            case VariationPrix prix -> new SimulationVue.ParametresVariation(Optional.empty(), Optional.empty(), Optional.empty(),
                    Optional.empty(), Optional.empty(), Optional.of(prix.pourcentage()), Optional.empty(), Optional.of(prix.denree()),
                    Optional.empty());
            case VariationPart part -> new SimulationVue.ParametresVariation(Optional.empty(), Optional.empty(), Optional.empty(),
                    Optional.empty(), Optional.empty(), Optional.of(part.pourcentage()), Optional.empty(), Optional.empty(),
                    Optional.of(part.mets().valeur()));
        };
    }
}
