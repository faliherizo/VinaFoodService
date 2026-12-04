package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.PrevoirPresencesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ContingentPresentVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.JourPresenceVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PrevisionPresencesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.FacteurPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.service.PrevisionPresence;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContextePrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Observation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Recommandation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Calcul de la prévision d'une période (VF-16) sur les données chargées une fois : effectif des contingents présents par jour
 * depuis le début de la fenêtre d'historique, présences réelles du site, facteurs déclarés de la période.
 */
public final class CalculPrevisions {

    private final PrevoirPresencesRequete requete;
    private final ParametresPrevision.Reglage reglage;
    private final LocalDate aujourdhui;
    private final Map<LocalDate, Integer> prevus;
    private final Map<PresenceReelle.Repas, Integer> reels;
    private final List<FacteurPrevision> facteurs;

    private CalculPrevisions(PrevoirPresencesRequete requete, ParametresPrevision.Reglage reglage, LocalDate aujourdhui,
                             Donnees donnees) {
        this.requete = requete;
        this.reglage = reglage;
        this.aujourdhui = aujourdhui;
        this.prevus = donnees.prevus;
        this.reels = donnees.reels;
        this.facteurs = donnees.facteurs;
    }

    /** Données chargées une fois pour la période. */
    private static final class Donnees {

        private final Map<LocalDate, Integer> prevus;
        private final Map<PresenceReelle.Repas, Integer> reels;
        private final List<FacteurPrevision> facteurs;

        private Donnees(Map<LocalDate, Integer> prevus, Map<PresenceReelle.Repas, Integer> reels, List<FacteurPrevision> facteurs) {
            this.prevus = prevus;
            this.reels = reels;
            this.facteurs = facteurs;
        }
    }

    public static CalculPrevisions charger(SourcesPrevision sources, PrevoirPresencesRequete requete,
                                    ParametresPrevision.Reglage reglage, Horloge horloge) {
        LocalDate premiereFin = requete.du().isAfter(horloge.aujourdhui()) ? horloge.aujourdhui().plusDays(1) : requete.du();
        LocalDate debut = premiereFin.minusDays(reglage.fenetre().valeur());
        Map<LocalDate, Integer> prevus = sources.cedules().presences(requete.locataire(), requete.site().valeur().toString(), debut,
                requete.au()).stream().collect(Collectors.toMap(JourPresenceVue::jour, CalculPrevisions::effectif));
        Map<PresenceReelle.Repas, Integer> reels = sources.presences().duSite(requete.locataire(), requete.site(), debut,
                requete.au()).stream().collect(Collectors.toMap(PresenceReelle::repas, presence -> presence.nombre().valeur()));
        return new CalculPrevisions(requete, reglage, horloge.aujourdhui(), new Donnees(prevus, reels,
                sources.facteurs().duSite(requete.locataire(), requete.site(), requete.du(), requete.au())));
    }

    public List<PrevisionPresencesVue.Ligne> lignes(PolitiquePrevision strategie, List<TypePrevisionVue> repas) {
        return requete.du().datesUntil(requete.au().plusDays(1))
                .flatMap(jour -> repas.stream().map(type -> ligne(strategie, jour, type.id()))).toList();
    }

    private PrevisionPresencesVue.Ligne ligne(PolitiquePrevision strategie, LocalDate jour, UUID type) {
        int prevu = prevus.getOrDefault(jour, 0);
        List<FacteurPrevision> duJour = facteurs.stream().filter(facteur -> facteur.couvre(jour)).toList();
        Recommandation recommandation = PrevisionPresence.prevoir(strategie,
                new ContextePrevision(prevu, historique(jour, type), reglage.minimum()), duJour);
        Integer reel = reels.get(repas(jour, type));
        PrevisionPresencesVue.Constat constat = reel == null ? new PrevisionPresencesVue.Constat(OptionalInt.empty(), OptionalInt.empty())
                : new PrevisionPresencesVue.Constat(OptionalInt.of(reel), OptionalInt.of(reel - recommandation.valeur()));
        return new PrevisionPresencesVue.Ligne(jour, type, prevu, prevision(recommandation), constat);
    }

    /**
     * Repas passés du même type, pour lesquels un réel existe, dans la fenêtre qui précède le jour prévu ; pour un jour futur, la
     * fenêtre s'achève aujourd'hui (aucun réel n'existe au-delà).
     */
    private List<Observation> historique(LocalDate jour, UUID type) {
        LocalDate fin = jour.isAfter(aujourdhui) ? aujourdhui.plusDays(1) : jour;
        return fin.minusDays(reglage.fenetre().valeur()).datesUntil(fin)
                .filter(passe -> reels.containsKey(repas(passe, type)))
                .map(passe -> new Observation(prevus.getOrDefault(passe, 0), reels.get(repas(passe, type)))).toList();
    }

    private PresenceReelle.Repas repas(LocalDate jour, UUID type) {
        return new PresenceReelle.Repas(requete.site(), jour, new TypeRepasId(type));
    }

    private static PrevisionPresencesVue.Prevision prevision(Recommandation recommandation) {
        return new PrevisionPresencesVue.Prevision(recommandation.valeur(), recommandation.intervalle().minimum(),
                recommandation.intervalle().maximum(), recommandation.strategie().code(), recommandation.repli(),
                recommandation.facteurs().stream().map(facteur -> new PrevisionPresencesVue.Facteur(facteur.source().name(),
                        facteur.typeId(), facteur.detail(), facteur.valeur(), facteur.effet())).toList());
    }

    private static int effectif(JourPresenceVue jour) {
        return jour.contingents().stream().mapToInt(ContingentPresentVue::effectif).sum();
    }
}
