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
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurExplicatif;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Observation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Recommandation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SourceFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Calcul de la prévision d'une période (VF-16) sur les données chargées une fois, pour tous les sites demandés (VF-81) : effectif des contingents présents par jour
 * depuis le début de la fenêtre d'historique, présences réelles du site, facteurs déclarés de la période. Une présence réelle exclue
 * des calculs par le traitement d'une anomalie (VF-39) reste affichée comme constat, mais n'entre pas dans l'historique : la
 * prévision publie combien elle en a écarté.
 */
public final class CalculPrevisions {

    private final PrevoirPresencesRequete requete;
    private final ParametresPrevision.Reglage reglage;
    private final LocalDate aujourdhui;
    private final Map<LocalDate, Integer> prevus;
    private final Map<PresenceReelle.Repas, Integer> reels;
    private final List<FacteurPrevision> facteurs;
    private final ExclusionsRepas exclusions;

    private CalculPrevisions(PrevoirPresencesRequete requete, ParametresPrevision.Reglage reglage, LocalDate aujourdhui,
                             Donnees donnees) {
        this.requete = requete;
        this.reglage = reglage;
        this.aujourdhui = aujourdhui;
        this.prevus = donnees.prevus;
        this.reels = donnees.reels;
        this.facteurs = donnees.facteurs;
        this.exclusions = donnees.exclusions;
    }

    /** Données chargées une fois pour la période. */
    private static final class Donnees {

        private final Map<LocalDate, Integer> prevus;
        private final Map<PresenceReelle.Repas, Integer> reels;
        private final List<FacteurPrevision> facteurs;
        private final ExclusionsRepas exclusions;

        private Donnees(Map<LocalDate, Integer> prevus, Map<PresenceReelle.Repas, Integer> reels, List<FacteurPrevision> facteurs,
                        ExclusionsRepas exclusions) {
            this.prevus = prevus;
            this.reels = reels;
            this.facteurs = facteurs;
            this.exclusions = exclusions;
        }
    }

    /**
     * Calculs de plusieurs sites sur la même période, leurs données lues une fois pour tous (VF-81, ADR 0163) : cédules, présences
     * réelles, exclusions et facteurs des sites en une lecture chacune, puis réparties site par site. Chaque site demandé a son calcul,
     * vide de données s'il n'en a aucune.
     */
    public static Map<SiteId, CalculPrevisions> chargerSites(SourcesPrevision sources, PrevisionSite.Sites demande,
                                                             ParametresPrevision.Reglage reglage, Horloge horloge) {
        LocalDate aujourdhui = horloge.aujourdhui();
        LocalDate premiereFin = demande.du().isAfter(aujourdhui) ? aujourdhui.plusDays(1) : demande.du();
        LocalDate debut = premiereFin.minusDays(reglage.fenetre().valeur());
        LocalDate dernierObserve = demande.au().isBefore(aujourdhui) ? demande.au() : aujourdhui;
        Lus lus = new Lus(sources.cedules().presencesDesSites(demande.locataire(),
                demande.sites().stream().map(site -> site.valeur().toString()).collect(Collectors.toSet()), debut, demande.au()),
                sources.presences().desSites(demande.locataire(), demande.sites(), debut, demande.au()).stream()
                        .collect(Collectors.groupingBy(presence -> presence.repas().site())),
                sources.facteurs().desSites(demande.locataire(), demande.sites(), demande.du(), demande.au()).stream()
                        .collect(Collectors.groupingBy(FacteurPrevision::site)),
                ExclusionsRepas.lireSites(sources.exclusions(), new ExclusionsRepas.Cibles(demande.locataire(), demande.sites()), debut,
                        dernierObserve));
        Map<SiteId, CalculPrevisions> calculs = new LinkedHashMap<>();
        demande.sites().forEach(site -> calculs.put(site, new CalculPrevisions(new PrevoirPresencesRequete(demande.locataire(), site,
                demande.du(), demande.au()), reglage, aujourdhui, lus.donnees(site))));
        return calculs;
    }

    /** Données des sites lues une fois pour tous, réparties ensuite site par site. */
    private record Lus(Map<String, List<JourPresenceVue>> cedules, Map<SiteId, List<PresenceReelle>> reels,
                       Map<SiteId, List<FacteurPrevision>> facteurs, Map<SiteId, ExclusionsRepas> exclusions) {

        Donnees donnees(SiteId site) {
            return new Donnees(cedules.getOrDefault(site.valeur().toString(), List.of()).stream()
                    .collect(Collectors.toMap(JourPresenceVue::jour, CalculPrevisions::effectif)),
                    reels.getOrDefault(site, List.of()).stream()
                            .collect(Collectors.toMap(PresenceReelle::repas, presence -> presence.nombre().valeur())),
                    facteurs.getOrDefault(site, List.of()), exclusions.getOrDefault(site, ExclusionsRepas.aucune()));
        }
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
        long ecartees = ecartees(jour, type);
        Integer reel = reels.get(repas(jour, type));
        PrevisionPresencesVue.Constat constat = reel == null ? new PrevisionPresencesVue.Constat(OptionalInt.empty(), OptionalInt.empty())
                : new PrevisionPresencesVue.Constat(OptionalInt.of(reel), OptionalInt.of(reel - recommandation.valeur()));
        return new PrevisionPresencesVue.Ligne(jour, type, prevu, prevision(recommandation, ecartees), constat);
    }

    /**
     * Repas passés du même type, pour lesquels un réel existe, dans la fenêtre qui précède le jour prévu ; pour un jour futur, la
     * fenêtre s'achève aujourd'hui (aucun réel n'existe au-delà).
     */
    private List<Observation> historique(LocalDate jour, UUID type) {
        return fenetre(jour).filter(passe -> reels.containsKey(repas(passe, type)) && !exclusions.presenceExclue(passe, type))
                .map(passe -> new Observation(prevus.getOrDefault(passe, 0), reels.get(repas(passe, type)))).toList();
    }

    /** Présences réelles de la fenêtre écartées parce qu'exclues des calculs. */
    private long ecartees(LocalDate jour, UUID type) {
        return fenetre(jour).filter(passe -> reels.containsKey(repas(passe, type)) && exclusions.presenceExclue(passe, type)).count();
    }

    private Stream<LocalDate> fenetre(LocalDate jour) {
        LocalDate fin = jour.isAfter(aujourdhui) ? aujourdhui.plusDays(1) : jour;
        return fin.minusDays(reglage.fenetre().valeur()).datesUntil(fin);
    }

    private PresenceReelle.Repas repas(LocalDate jour, UUID type) {
        return new PresenceReelle.Repas(requete.site(), jour, new TypeRepasId(type));
    }

    private static PrevisionPresencesVue.Prevision prevision(Recommandation recommandation, long ecartees) {
        List<FacteurExplicatif> facteurs = new ArrayList<>(recommandation.facteurs());
        if (ecartees > 0) {
            facteurs.add(new FacteurExplicatif(SourceFacteur.EXCLUSIONS, Optional.empty(), "", BigDecimal.valueOf(ecartees), 0));
        }
        return new PrevisionPresencesVue.Prevision(recommandation.valeur(), recommandation.intervalle().minimum(),
                recommandation.intervalle().maximum(), recommandation.strategie().code(), recommandation.repli(),
                facteurs.stream().map(facteur -> new PrevisionPresencesVue.Facteur(facteur.source().name(),
                        facteur.typeId(), facteur.detail(), facteur.valeur(), facteur.effet())).toList());
    }

    private static int effectif(JourPresenceVue jour) {
        return jour.contingents().stream().mapToInt(ContingentPresentVue::effectif).sum();
    }
}
