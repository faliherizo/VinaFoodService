package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.SimulerRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.VariationsValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioResumeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ScenarioSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.NomScenario;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RemplacementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ScenarioId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPart;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPresences;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPrix;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.ScenarioSimulationJpa;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Scénario de simulation ⇄ ligne de {@code menu.scenario_simulation} (ADR 0151) : les variations sont un tableau JSON de la forme
 * saisie, relu par la même validation qu'à la saisie.
 */
@Component
public class SimulationPersistanceMappeur {

    /** Une variation telle qu'enregistrée : nature et champs de sa nature (les autres absents). */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record VariationJson(String nature, Integer jour, UUID typeRepasId, UUID remplaceId, UUID proposeId, String mode,
                                BigDecimal valeur, UUID contingentId, UUID denreeId, UUID metsId) {
    }

    private static final TypeReference<List<VariationJson>> VARIATIONS = new TypeReference<>() {
    };

    private final JsonMapper json;

    public SimulationPersistanceMappeur(JsonMapper json) {
        this.json = json;
    }

    public ScenarioSimulationJpa enregistrement(ScenarioSimulation scenario) {
        ScenarioSimulation.Definition definition = scenario.definition();
        return new ScenarioSimulationJpa(new ScenarioSimulationJpa.Cle(scenario.locataire().valeur(), scenario.id().valeur()),
                definition.cycle().valeur(), new ScenarioSimulationJpa.Definition(definition.nom().valeur(), definition.periode().du(),
                definition.periode().jours(), json.writeValueAsString(definition.variations().liste().stream()
                        .map(SimulationPersistanceMappeur::variation).toList())),
                new ScenarioSimulationJpa.Creation(scenario.creation().par().sujet(), scenario.creation().le()));
    }

    public ScenarioSimulation domaine(ScenarioSimulationJpa jpa) {
        return new ScenarioSimulation(new ScenarioId(jpa.id()), new LocataireId(jpa.locataireId()),
                new ScenarioSimulation.Definition(new CycleId(jpa.cycleId()), new NomScenario(jpa.definition().nom()), periode(jpa),
                        variations(jpa)), new Acte(new Acteur(jpa.creation().par()), jpa.creation().le()));
    }

    public ScenarioVue vue(ScenarioSimulationJpa jpa) {
        return new ScenarioVue(resume(jpa), periode(jpa), variations(jpa));
    }

    public ScenarioResumeVue resume(ScenarioSimulationJpa jpa) {
        return new ScenarioResumeVue(jpa.id(), jpa.definition().nom(), jpa.definition().dateDebut(), jpa.definition().jours(),
                json.readValue(jpa.definition().variations(), VARIATIONS).size(), jpa.creation().par(), jpa.creation().le());
    }

    private static Horizon periode(ScenarioSimulationJpa jpa) {
        return new Horizon(jpa.definition().dateDebut(), jpa.definition().jours());
    }

    private Variations variations(ScenarioSimulationJpa jpa) {
        return VariationsValidation.valider(json.readValue(jpa.definition().variations(), VARIATIONS).stream()
                .map(SimulationPersistanceMappeur::saisie).toList());
    }

    private static SimulerRequete.Variation saisie(VariationJson variation) {
        return new SimulerRequete.Variation(variation.nature(), new SimulerRequete.Repas(variation.jour(), variation.typeRepasId()),
                new SimulerRequete.Mets(variation.remplaceId(), variation.proposeId(), variation.metsId()),
                new SimulerRequete.Valeur(variation.mode(), variation.valeur(), variation.contingentId(), variation.denreeId()));
    }

    static VariationJson variation(Variation variation) {
        return switch (variation) {
            case RemplacementMets remplacement -> new VariationJson(remplacement.nature(), remplacement.repas().map(RepasDuCycle::jour)
                    .orElse(null), remplacement.repas().map(repas -> repas.typeRepas().valeur()).orElse(null),
                    remplacement.remplace().valeur(), remplacement.propose().valeur(), null, null, null, null, null);
            case VariationPresences presences -> new VariationJson(presences.nature(), null, null, null, null, presences.mode().name(),
                    presences.valeur(), presences.contingent().orElse(null), null, null);
            case VariationPrix prix -> new VariationJson(prix.nature(), null, null, null, null, null, prix.pourcentage(), null,
                    prix.denree(), null);
            case VariationPart part -> new VariationJson(part.nature(), null, null, null, null, null, part.pourcentage(), null, null,
                    part.mets().valeur());
        };
    }
}
