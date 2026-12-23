package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.AccuserAlerteGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BudgetSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceBudgets;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.RemplacerParametresAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSurveillance;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.DenreesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.InventaireAlertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SurplusPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.AlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LireParametresAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.RechercherDenreesAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.LecturesAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ReferencesAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceCongelations;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceEcartsInventaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceLotsPerimes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceLotsPrioritaires;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourcePertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceStocksCritiques;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceSurplus;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DenreePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EcheanceAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PositionAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Banc des alertes (VF-14) : deux sites, horloge au 5 décembre 2026, lectures de l'inventaire, de la production et des surplus
 * fixées par site, paramètres et accusés en mémoire, permissions réglables (absente : non détenue ; vide : tout le tenant).
 */
public final class BancAlertes {

    public static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 5);
    public static final ZoneId FUSEAU = ZoneId.of("America/Toronto");
    public static final Acteur CHEF = new Acteur("chef");

    public final LocataireId locataire = new LocataireId(UUID.randomUUID());
    public final UUID camp = UUID.randomUUID();
    public final UUID cafeteria = UUID.randomUUID();
    public final UUID kg = UUID.randomUUID();
    public final UUID farine = UUID.randomUUID();
    public final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-12-05T15:00:00Z"));
    public final Inventaire inventaire = new Inventaire();
    public final Map<UUID, List<EcheanceAlerteVue>> surplus = new HashMap<>();
    public final ProductionPilotageMemoire production = new ProductionPilotageMemoire();
    public final ParametresAlertesRepositoryMemoire parametres = new ParametresAlertesRepositoryMemoire();
    public final AccusesAlertesMemoire accuses = new AccusesAlertesMemoire();
    public final Map<UUID, DenreePilotageVue> denrees = new HashMap<>();
    public final Map<String, Optional<Set<UUID>>> permissions = new HashMap<>();
    public final LectureUniqueDirecte lecture = new LectureUniqueDirecte();
    public final List<BudgetSitePilotageVue> budgets = new ArrayList<>();
    public boolean surplusEnPanne;

    /** Lectures de l'inventaire fixées par site, filtrées comme le port publié. */
    public static final class Inventaire implements InventaireAlertesPilotage {

        public final Map<UUID, List<EcheanceAlerteVue>> lots = new HashMap<>();
        public final Map<UUID, List<EcheanceAlerteVue>> congelations = new HashMap<>();
        public final Map<UUID, List<PositionAlerteVue>> positions = new HashMap<>();
        public boolean enPanne;

        public int lectures;

        @Override
        public Map<UUID, List<EcheanceAlerteVue>> lots(LocataireId locataire, CriteresSurveillance.Echeances echeances) {
            verifier();
            return echues(lots, echeances);
        }

        @Override
        public Map<UUID, List<EcheanceAlerteVue>> congelations(LocataireId locataire, CriteresSurveillance.Echeances echeances) {
            verifier();
            return echues(congelations, echeances);
        }

        @Override
        public Map<UUID, List<PositionAlerteVue>> positions(LocataireId locataire, CriteresSurveillance.Positions demande) {
            verifier();
            return parSite(positions, demande.sites(), position -> demande.denrees().contains(position.denreeId())
                    || demande.ecartMinimumPourcentage().flatMap(minimum -> position.dernierCompte()
                    .flatMap(PositionAlerteVue.Compte::ecartPourcentage).filter(ecart -> ecart.abs().compareTo(BigDecimal.valueOf(minimum))
                            >= 0)).isPresent());
        }

        private void verifier() {
            lectures++;
            if (enPanne) {
                throw new IllegalStateException("inventaire indisponible");
            }
        }

        private static Map<UUID, List<EcheanceAlerteVue>> echues(Map<UUID, List<EcheanceAlerteVue>> parSite,
                                                                 CriteresSurveillance.Echeances demande) {
            return parSite(parSite, demande.sites(), objet -> !objet.echeance().isAfter(demande.auPlusTard()));
        }
    }

    /** Lignes des sites demandés retenues par le filtre, par site, comme les ports publiés ; un site sans ligne est absent. */
    public static <T> Map<UUID, List<T>> parSite(Map<UUID, List<T>> lignes, Set<UUID> sites, Predicate<T> retenue) {
        Map<UUID, List<T>> lues = new HashMap<>();
        lignes.forEach((site, duSite) -> {
            List<T> retenues = duSite.stream().filter(retenue).toList();
            if (sites.contains(site) && !retenues.isEmpty()) {
                lues.put(site, retenues);
            }
        });
        return lues;
    }

    /** Toutes les lectures des sources, sur le tenant entier. */
    public BancAlertes toutLeTenant() {
        permissions.put(SourceAlertes.LECTURE_INVENTAIRE, Optional.empty());
        permissions.put(SourceAlertes.LECTURE_PRODUCTION, Optional.empty());
        permissions.put("pilotage.alertes.configurer", Optional.empty());
        return this;
    }

    public void limiter(String permission, UUID... sites) {
        permissions.put(permission, Optional.of(Set.of(sites)));
    }

    public PorteeUtilisateur portee() {
        return permission -> permissions.getOrDefault(permission, Optional.of(Set.of()));
    }

    public List<SitePilotageVue> sites() {
        return List.of(new SitePilotageVue(camp, "Camp Lac-Vert"), new SitePilotageVue(cafeteria, "Cafétéria Centre-Nord"));
    }

    public CalculAlertes calcul() {
        SurplusPilotage lecteurSurplus = (locataire, jour) -> {
            if (surplusEnPanne) {
                throw new IllegalStateException("production indisponible");
            }
            return parSite(surplus, jour.sites(), objet -> !objet.echeance().isBefore(jour.auPlusTard()));
        };
        List<SourceAlertes> sources = List.of(new SourceLotsPrioritaires(inventaire), new SourceLotsPerimes(inventaire),
                new SourceCongelations(inventaire), new SourceSurplus(lecteurSurplus), new SourceStocksCritiques(inventaire),
                new SourceEcartsInventaire(inventaire, FUSEAU), new SourcePertes(production));
        return new CalculAlertes(new LecturesAlertes(locataire -> sites(), parametres, locataire -> Map.of(kg, "KG"), accuses),
                portee(), sources, horloge);
    }

    /** Calcul des seules alertes de budget, sur la consommation publiée que le test fixe dans {@link #budgets}. */
    public CalculAlertes calculDesBudgets() {
        return new CalculAlertes(new LecturesAlertes(locataire -> sites(), parametres, locataire -> Map.of(kg, "KG"), accuses),
                portee(), List.of(new SourceBudgets((locataire, sites, jour) -> List.copyOf(budgets))), horloge);
    }

    public AccuserAlerteGestionnaire accuserDesBudgets() {
        return new AccuserAlerteGestionnaire(calculDesBudgets(), accuses, UUID::randomUUID, horloge);
    }

    public AlertesGestionnaire alertes() {
        return new AlertesGestionnaire(calcul(), lecture);
    }

    public AccuserAlerteGestionnaire accuser() {
        return new AccuserAlerteGestionnaire(calcul(), accuses, UUID::randomUUID, horloge);
    }

    public RemplacerParametresAlertesGestionnaire remplacer() {
        return new RemplacerParametresAlertesGestionnaire(parametres, new ReferencesAlertes(
                catalogue(), locataire -> sites()), portee(), horloge);
    }

    public LireParametresAlertesGestionnaire lire() {
        return new LireParametresAlertesGestionnaire(parametres, catalogue());
    }

    public RechercherDenreesAlertesGestionnaire rechercher() {
        return new RechercherDenreesAlertesGestionnaire(catalogue());
    }

    /** Catalogue des denrées du banc : celles demandées qui y figurent ; recherche sur le nom, sans casse, triée par nom. */
    private DenreesPilotage catalogue() {
        return new DenreesPilotage() {
            @Override
            public Map<UUID, DenreePilotageVue> denrees(LocataireId locataire, Set<UUID> demandees) {
                Map<UUID, DenreePilotageVue> lues = new HashMap<>(denrees);
                lues.keySet().retainAll(demandees);
                return lues;
            }

            @Override
            public List<DenreePilotageVue> rechercher(LocataireId locataire, String texte) {
                return denrees.values().stream().filter(denree -> denree.nom().toLowerCase(Locale.ROOT).contains(texte.toLowerCase(Locale.ROOT)))
                        .sorted(Comparator.comparing(DenreePilotageVue::nom)).toList();
            }
        };
    }

    /** Lot, produit congelé ou surplus à échéance. */
    public EcheanceAlerteVue echeance(String nom, LocalDate echeance, String quantite, Optional<UUID> unite) {
        return new EcheanceAlerteVue(UUID.randomUUID(), nom, Optional.of("L-" + echeance), echeance, new BigDecimal(quantite), unite);
    }

    /** Position d'une denrée au stock théorique donné, avec un compte facultatif (écart en %). */
    public PositionAlerteVue position(UUID denree, String theorique, Optional<String> ecart) {
        return new PositionAlerteVue(denree, "Farine tout usage", kg, new BigDecimal(theorique), ecart.map(pourcentage ->
                new PositionAlerteVue.Compte(new BigDecimal("18"), Instant.parse("2026-12-01T12:00:00Z"),
                        Optional.of(new BigDecimal(pourcentage)))));
    }

    public void ajouter(Map<UUID, List<EcheanceAlerteVue>> parSite, UUID site, EcheanceAlerteVue objet) {
        parSite.computeIfAbsent(site, cle -> new ArrayList<>()).add(objet);
    }
}
