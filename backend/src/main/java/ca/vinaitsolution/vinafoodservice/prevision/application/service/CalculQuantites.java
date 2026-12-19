package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.prevision.application.vue.MetsConnuVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.QuantitesRecommandeesVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiqueQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContexteQuantite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EstimationPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Frequentation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PartMets;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.QuantiteRecommandee;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SourceQuantite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SurplusMets;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Quantité recommandée de chaque mets d'un repas (VF-18, ADR 0138), sur les données chargées une fois pour le repas : sa part (celle
 * de son type estimée par la popularité, partagée entre les mets du type, sinon des parts égales), la consommation observée du repas
 * et les surplus du mets, par la stratégie du tenant. Les services écartés de la consommation parce qu'exclus des calculs (VF-39) sont
 * publiés en dernier facteur, sans effet.
 */
public record CalculQuantites(Frequentation frequentation, MetsDuRepas mets, Optional<EstimationPopularite> popularite,
                              ConsommationRepas.Observee consommation, Map<RecetteId, BigDecimal> surplus, Strategie strategie) {

    public CalculQuantites {
        Objects.requireNonNull(frequentation, "frequentation");
        Objects.requireNonNull(mets, "mets");
        Objects.requireNonNull(popularite, "popularite");
        Objects.requireNonNull(consommation, "consommation");
        surplus = Map.copyOf(surplus);
        Objects.requireNonNull(strategie, "strategie");
    }

    /** La stratégie choisie par le tenant et son réglage. */
    public record Strategie(PolitiqueQuantites politique, ParametresQuantites.Reglage reglage) {

        public Strategie {
            Objects.requireNonNull(politique, "politique");
            Objects.requireNonNull(reglage, "reglage");
        }
    }

    /** La quantité d'un mets connu du bottin ; vide pour un mets inconnu. */
    public Optional<QuantitesRecommandeesVue.Quantite> quantite(MetsDuRepas.Ligne ligne) {
        return ligne.connu().map(connu -> recommander(ligne.recette(), connu));
    }

    private QuantitesRecommandeesVue.Quantite recommander(RecetteId recette, MetsConnuVue connu) {
        PartMets part = part(connu.type());
        SurplusMets disponible = new SurplusMets(surplus.getOrDefault(recette, BigDecimal.ZERO), strategie.reglage().deduireSurplus());
        QuantiteRecommandee quantite = strategie.politique().recommander(new ContexteQuantite(frequentation, part,
                consommation.consommation(), disponible, strategie.reglage().minimum()));
        List<QuantitesRecommandeesVue.Facteur> facteurs = new ArrayList<>(quantite.facteurs().stream()
                .map(facteur -> new QuantitesRecommandeesVue.Facteur(facteur.source().name(), facteur.retenu(), facteur.valeur(),
                        facteur.effet(), facteur.observations())).toList());
        if (consommation.ecartes() > 0) {
            facteurs.add(new QuantitesRecommandeesVue.Facteur(SourceQuantite.EXCLUSIONS.name(), false,
                    BigDecimal.valueOf(consommation.ecartes()), 0, consommation.ecartes()));
        }
        return new QuantitesRecommandeesVue.Quantite(quantite.portions(), quantite.intervalle().minimum(),
                quantite.intervalle().maximum(), part.pourcentage(), quantite.strategie().code(), quantite.repli(), facteurs);
    }

    private PartMets part(TypePlatId type) {
        int duType = mets.duType(type);
        return popularite.filter(EstimationPopularite::estimee)
                .flatMap(estimation -> estimation.parts().stream().filter(part -> part.type().equals(type)).findFirst())
                .map(part -> PartMets.duType(part, duType))
                .orElseGet(() -> PartMets.egale(mets.types().size(), duType));
    }
}
