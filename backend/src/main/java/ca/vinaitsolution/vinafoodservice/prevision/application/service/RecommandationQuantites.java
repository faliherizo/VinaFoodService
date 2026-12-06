package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.prevision.application.port.SurplusUtilisables;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.PrevoirPresencesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.RecommanderQuantitesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.MetsConnuVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PopulariteVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PrevisionPresencesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.QuantitesRecommandeesVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ChoixOfferts;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ConsommationObservee;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EstimationPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Frequentation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Intervalle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Quantités recommandées des mets d'un repas d'un site (VF-18, EF-25, EF-64 ; ADR 0104, 0138), sans portée d'utilisateur : le
 * gestionnaire de requête la vérifie avant. Les mets du menu approuvé et ceux demandés, les présences prévues du repas (VF-16), la
 * popularité de ses choix (VF-17), la consommation observée et les surplus utilisables, par la stratégie du tenant.
 */
public class RecommandationQuantites {

    private final SourcesQuantites sources;
    private final EstimationsPopularite popularite;
    private final EnvironnementQuantites environnement;

    public RecommandationQuantites(SourcesQuantites sources, EstimationsPopularite popularite, EnvironnementQuantites environnement) {
        this.sources = sources;
        this.popularite = popularite;
        this.environnement = environnement;
    }

    /** Ce que la lecture a établi pour le repas : jour, aujourd'hui, paramètres et mets. */
    private record Repas(RecommanderQuantitesRequete requete, LocalDate jour, LocalDate aujourdhui, ParametresQuantites parametres,
                         MetsDuRepas mets) {
    }

    public QuantitesRecommandeesVue recommander(RecommanderQuantitesRequete requete) {
        LocalDate aujourdhui = popularite.horloge().aujourdhui();
        LocalDate jour = requete.jour().orElse(aujourdhui);
        Repas repas = new Repas(requete, jour, aujourdhui, sources.parametresDe(requete.locataire()), MetsDuRepas.lire(sources, requete,
                jour));
        Optional<PrevisionPresencesVue.Prevision> frequentation = frequentation(repas);
        Optional<Estimee> estimee = estimer(repas);
        Optional<CalculQuantites> calcul = frequentation.map(prevision -> calcul(repas, prevision, estimee));
        ParametresQuantites.Reglage reglage = repas.parametres().reglage();
        return new QuantitesRecommandeesVue(new QuantitesRecommandeesVue.Parametres(reglage.strategie().code(),
                repas.parametres().revision().version().numero(), reglage.deduireSurplus()),
                new QuantitesRecommandeesVue.Repas(jour, requete.typeRepas().valeur(), repas.mets().menuPublie()), frequentation,
                estimee.map(Estimee::vue), repas.mets().lignes().stream().map(ligne -> mets(ligne, calcul)).toList());
    }

    private Optional<PrevisionPresencesVue.Prevision> frequentation(Repas repas) {
        RecommanderQuantitesRequete requete = repas.requete();
        return environnement.presences().prevoir(new PrevoirPresencesRequete(requete.locataire(), requete.site(), repas.jour(),
                repas.jour())).lignes().stream().filter(ligne -> ligne.typeRepasId().equals(requete.typeRepas().valeur()))
                .findFirst().map(PrevisionPresencesVue.Ligne::prevision);
    }

    /** La popularité estimée des choix du repas et sa vue publiée. */
    private record Estimee(EstimationPopularite estimation, PopulariteVue vue) {
    }

    private Optional<Estimee> estimer(Repas repas) {
        Set<TypePlatId> types = repas.mets().types();
        if (types.isEmpty() || types.size() > ChoixOfferts.MAXIMUM) {
            return Optional.empty();
        }
        RecommanderQuantitesRequete requete = repas.requete();
        ChoixOfferts choix = ChoixOfferts.de(types);
        ParametresPopularite parametres = popularite.parametres(requete.locataire());
        DonneesPopularite donnees = DonneesPopularite.charger(popularite.sources(), new DonneesPopularite.Cible(requete.locataire(),
                requete.site(), parametres.reglage(), Set.of(requete.typeRepas())), List.of(repas.jour()), repas.aujourdhui());
        EstimationPopularite estimation = donnees.estimer(popularite.strategie(parametres), repas.jour(), requete.typeRepas(), choix);
        return Optional.of(new Estimee(estimation, PublicationPopularite.vue(repas.jour(), requete.typeRepas(), choix, estimation)));
    }

    private CalculQuantites calcul(Repas repas, PrevisionPresencesVue.Prevision prevision, Optional<Estimee> estimee) {
        RecommanderQuantitesRequete requete = repas.requete();
        ParametresQuantites.Reglage reglage = repas.parametres().reglage();
        ConsommationObservee consommation = ConsommationRepas.observer(popularite.sources().portions(), environnement.reelles(),
                new ConsommationRepas.Cible(requete.locataire(), requete.site(), requete.typeRepas(), reglage.fenetre()),
                DonneesPopularite.fin(repas.jour(), repas.aujourdhui()));
        Set<RecetteId> connus = repas.mets().lignes().stream().filter(ligne -> ligne.connu().isPresent())
                .map(MetsDuRepas.Ligne::recette).collect(Collectors.toSet());
        Map<RecetteId, BigDecimal> surplus = connus.isEmpty() ? Map.of() : sources.surplus().portions(requete.locataire(),
                new SurplusUtilisables.Demande(requete.site(), repas.jour(), requete.typeRepas(), connus));
        return new CalculQuantites(new Frequentation(prevision.valeur(), new Intervalle(prevision.minimum(), prevision.maximum())),
                repas.mets(), estimee.map(Estimee::estimation), consommation, surplus,
                new CalculQuantites.Strategie(environnement.strategies().strategie(reglage.strategie()), reglage));
    }

    private static QuantitesRecommandeesVue.MetsRecommande mets(MetsDuRepas.Ligne ligne, Optional<CalculQuantites> calcul) {
        return new QuantitesRecommandeesVue.MetsRecommande(ligne.recette().valeur(), ligne.connu().map(MetsConnuVue::nom),
                ligne.connu().map(connu -> connu.type().valeur()), ligne.auMenu(), calcul.flatMap(quantites -> quantites.quantite(ligne)));
    }
}
