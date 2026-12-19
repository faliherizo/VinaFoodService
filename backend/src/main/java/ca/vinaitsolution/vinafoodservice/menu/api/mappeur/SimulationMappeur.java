package ca.vinaitsolution.vinafoodservice.menu.api.mappeur;

import ca.vinaitsolution.vinafoodservice.menu.api.dto.ComparaisonScenariosReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ContingentSimuleReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.DenreeSimuleeReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.EffetVariationSimuleeReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.FacteurRecommandationReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.IndicateurSimuleReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.MetsSimuleReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.PartielsSimulationReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ScenarioResumeReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.SimulationReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.VariationSimulationDemande;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.VariationSimuleeReponse;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.SimulerRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ComparaisonVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioResumeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SimulationVue;

import java.util.List;
import java.util.Optional;

/** Demandes et vues de la simulation ⇄ HTTP (VF-20). */
public final class SimulationMappeur {

    private SimulationMappeur() {
    }

    /** Variations saisies, dans leur ordre ; une liste absente n'en porte aucune. */
    public static List<SimulerRequete.Variation> saisies(List<VariationSimulationDemande> demandes) {
        return Optional.ofNullable(demandes).orElse(List.of()).stream().map(SimulationMappeur::saisie).toList();
    }

    private static SimulerRequete.Variation saisie(VariationSimulationDemande demande) {
        VariationSimulationDemande lue = Optional.ofNullable(demande)
                .orElse(new VariationSimulationDemande(null, null, null, null, null, null, null, null, null, null));
        return new SimulerRequete.Variation(lue.nature(), new SimulerRequete.Repas(lue.jour(), lue.typeRepasId()),
                new SimulerRequete.Mets(lue.remplaceId(), lue.proposeId(), lue.metsId()),
                new SimulerRequete.Valeur(lue.mode(), lue.valeur(), lue.contingentId(), lue.denreeId()));
    }

    public static SimulationReponse simulation(SimulationVue vue) {
        SimulationVue.Contexte contexte = vue.contexte();
        SimulationVue.Partiels partiels = contexte.partiels();
        return new SimulationReponse(contexte.cycle().id(), contexte.cycle().version(), contexte.cycle().etat(),
                contexte.cycle().modifiable(), contexte.periode().du(), contexte.periode().au(), contexte.periode().jours(),
                contexte.calculeLe(), contexte.montantsVisibles(), new PartielsSimulationReponse(partiels.coutReference(),
                partiels.coutScenario(), partiels.achatsReference(), partiels.achatsScenario()),
                contexte.scenario().map(SimulationMappeur::resume).orElse(null),
                vue.indicateurs().stream().map(SimulationMappeur::indicateur).toList(),
                vue.mets().stream().map(mets -> new MetsSimuleReponse(mets.recetteId(), mets.nom().orElse(null), mets.reference(),
                        mets.scenario())).toList(),
                vue.denrees().stream().map(SimulationMappeur::denree).toList(),
                vue.variations().stream().map(SimulationMappeur::variation).toList(),
                vue.facteurs().stream().map(facteur -> new FacteurRecommandationReponse(facteur.code(), facteur.valeur())).toList(),
                vue.contingents().stream().map(contingent -> new ContingentSimuleReponse(contingent.id(), contingent.nom())).toList());
    }

    public static ComparaisonScenariosReponse comparaison(ComparaisonVue vue) {
        return new ComparaisonScenariosReponse(vue.simulations().stream().map(SimulationMappeur::simulation).toList());
    }

    public static ScenarioResumeReponse resume(ScenarioResumeVue vue) {
        return new ScenarioResumeReponse(vue.id(), vue.nom(), vue.du(), vue.jours(), vue.variations(), vue.creePar(), vue.creeLe());
    }

    private static IndicateurSimuleReponse indicateur(SimulationVue.IndicateurSimule indicateur) {
        return new IndicateurSimuleReponse(indicateur.code(), indicateur.reference(), indicateur.scenario(), indicateur.ecart(),
                indicateur.effets().stream().map(effet -> new EffetVariationSimuleeReponse(effet.rang(), effet.nature(), effet.effet()))
                        .toList());
    }

    private static DenreeSimuleeReponse denree(SimulationVue.DenreeSimulee denree) {
        return new DenreeSimuleeReponse(denree.denreeId(), denree.nom().orElse(null), denree.unitePrincipaleId().orElse(null),
                denree.stock(), denree.reference().besoin(), denree.scenario().besoin(), denree.reference().achat(),
                denree.scenario().achat());
    }

    private static VariationSimuleeReponse variation(SimulationVue.VariationSimulee variation) {
        SimulationVue.ParametresVariation parametres = variation.parametres();
        return new VariationSimuleeReponse(variation.rang(), variation.nature(), variation.repasTouches(),
                parametres.jour().orElse(null), parametres.typeRepasId().orElse(null), parametres.remplaceId().orElse(null),
                parametres.proposeId().orElse(null), parametres.mode().orElse(null), parametres.valeur().orElse(null),
                parametres.contingentId().orElse(null), parametres.denreeId().orElse(null), parametres.metsId().orElse(null));
    }
}
