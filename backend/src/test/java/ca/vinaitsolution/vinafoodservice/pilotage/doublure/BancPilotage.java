package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.doublure.DonneesExcluesMemoire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ClassementsPertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CoutsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.RenduRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.EvolutionCoutsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.ExporterRapportGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.RapportCoutsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.ReferencesPilotageGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.AssemblageRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.BornesJournee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAchats;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculCoutConvive;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculValeurInventaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DecoupagePrestataires;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.PorteePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AffectationPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.RapportCoutsVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CoutUnitaire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Banc d'essai du pilotage : doublures des ports, portée réglable, horloge fixée au 5 décembre 2026. */
public final class BancPilotage {


    public static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 5);

    public final LocataireId locataire = new LocataireId(UUID.randomUUID());
    public final UUID camp = UUID.randomUUID();
    public final UUID cafeteria = UUID.randomUUID();
    public final UUID diner = UUID.randomUUID();
    public final UUID souper = UUID.randomUUID();
    public final UUID prestataire = UUID.randomUUID();
    public final UUID fournisseur = UUID.randomUUID();
    public final UUID farineux = UUID.randomUUID();
    /** Causes et catégories de pertes du tenant (VF-98). */
    public final UUID refus = UUID.randomUUID();
    public final UUID retours = UUID.randomUUID();
    public final ClassementsPertesMemoire classements = new ClassementsPertesMemoire();
    /** Fuseau du tenant : une journée commence à minuit à Toronto (VF-51). */
    public final BornesJournee journees = new BornesJournee(ZoneId.of("America/Toronto"));
    public final AchatsPilotageMemoire achats = new AchatsPilotageMemoire();
    public final ValorisationInventairePilotageMemoire valorisation = new ValorisationInventairePilotageMemoire();
    public final PresencesConvivesPilotageMemoire presences = new PresencesConvivesPilotageMemoire();
    public final ProductionPilotageMemoire production = new ProductionPilotageMemoire();
    /** Repas dont la production est exclue des calculs par le traitement d'une anomalie (VF-39). */
    public final DonneesExcluesMemoire exclusions = new DonneesExcluesMemoire();
    public final Couts couts = new Couts();
    public final Rendu rendu = new Rendu();
    public final LectureUniqueDirecte lecture = new LectureUniqueDirecte();
    public final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-12-05T15:00:00Z"));
    /** Sites où valent les permissions de pilotage et de coût ; vide : tout le tenant. */
    public Optional<Set<UUID>> sitesPilotage = Optional.empty();
    public Optional<Set<UUID>> sitesCout = Optional.empty();
    /** Sites où valent les lectures des modules sources (approvisionnement, inventaire) ; vide : tout le tenant (VF-51). */
    public Optional<Set<UUID>> sitesSource = Optional.empty();
    /** Part de la personne (ADR 0195) : le site entier par défaut, comme le donneur d'ordre. */
    public PartBudget part = new PartBudget.SiteEntier();
    /** Affectations datées des prestataires (VF-98) : Services Boréal dessert le camp depuis 2020 ; intervalles demandés retenus. */
    public final List<AffectationPilotageVue> affectations = new ArrayList<>();
    public final List<List<LocalDate>> intervallesAffectations = new ArrayList<>();

    public BancPilotage() {
        affectations.add(new AffectationPilotageVue(camp, prestataire, "Services Boréal", LocalDate.of(2020, 1, 1), Optional.empty()));
    }

    /** Coûts par portion fixés par site, jour de version, jour des prix et recette ; demandes retenues. */
    public static final class Couts implements CoutsPilotage {

        public final List<Demande> demandes = new ArrayList<>();
        private final Map<List<Object>, CoutUnitaire> fixes = new HashMap<>();

        public void fixer(UUID site, Jours jours, UUID recette, String montant) {
            fixes.put(List.of(site, jours.version(), jours.prix(), recette), new CoutUnitaire(new BigDecimal(montant), false));
        }

        /** Jour de la version et jour des prix d'un coût fixé. */
        public record Jours(LocalDate version, LocalDate prix) {
        }

        @Override
        public Map<UUID, Map<UUID, CoutUnitaire>> couts(LocataireId locataire, Demande demande) {
            demandes.add(demande);
            Map<UUID, Map<UUID, CoutUnitaire>> rendus = new HashMap<>();
            demande.recettes().forEach((site, recettes) -> recettes.forEach(recette -> Optional.ofNullable(fixes.get(List.of(site,
                    demande.jourVersion(), demande.jourPrix(), recette))).ifPresent(cout -> rendus.computeIfAbsent(site,
                    cle -> new HashMap<>()).put(recette, cout))));
            return rendus;
        }
    }

    /** Libellés des causes et des catégories de pertes, par langue (VF-98). */
    public final class ClassementsPertesMemoire implements ClassementsPertesPilotage {

        @Override
        public Map<UUID, String> causes(LocataireId locataire, String langue) {
            return Map.of(refus, "Refus des usagers " + langue);
        }

        @Override
        public Map<UUID, String> categories(LocataireId locataire, String langue) {
            return Map.of(retours, "Retours de cabarets " + langue);
        }
    }

    /** Rendu qui retient le rapport reçu. */
    public static final class Rendu implements RenduRapport {

        public RapportCoutsVue recu;
        public String langue;

        @Override
        public byte[] csv(RapportCoutsVue rapport, String langue) {
            recu = rapport;
            this.langue = langue;
            return new byte[] {'c'};
        }

        @Override
        public byte[] pdf(RapportCoutsVue rapport, String langue) {
            recu = rapport;
            this.langue = langue;
            return new byte[] {'p'};
        }
    }

    public PorteePilotage portee() {
        PorteeUtilisateur portee = permission -> switch (permission) {
            case "pilotage.lire" -> sitesPilotage;
            case "cout.lire" -> sitesCout;
            default -> sitesSource;
        };
        return new PorteePilotage(portee, locataire -> List.of(new SitePilotageVue(camp, "Camp Lac-Vert"),
                new SitePilotageVue(cafeteria, "Cafétéria Centre-Nord")));
    }

    public AssemblageRapport assemblage() {
        return new AssemblageRapport(portee(), calcul(), new AssemblageRapport.Sources(
                (locataire, langue) -> Map.of(diner, "Dîner " + langue), locataire -> Map.of(fournisseur, "Fournisseur Nord"),
                (locataire, langue) -> Map.of(farineux, "Farineux " + langue), classements), horloge);
    }

    public CalculRapport calcul() {
        return new CalculRapport(production, couts, exclusions, Map.of(TypeRapport.ACHATS, new CalculAchats(achats),
                TypeRapport.VALEUR_INVENTAIRE, new CalculValeurInventaire(valorisation, journees),
                TypeRapport.COUT_CONVIVE, new CalculCoutConvive(new CalculCoutConvive.Sources(valorisation, presences), journees)),
                decoupage());
    }

    /** Découpage par prestataire sur les affectations et la part du banc (VF-98). */
    public DecoupagePrestataires decoupage() {
        return new DecoupagePrestataires((locataire, du, au) -> {
            intervallesAffectations.add(List.of(du, au));
            return List.copyOf(affectations);
        }, () -> part);
    }

    public ReferencesPilotageGestionnaire references() {
        return new ReferencesPilotageGestionnaire(portee());
    }

    public RapportCoutsGestionnaire rapport() {
        return new RapportCoutsGestionnaire(assemblage(), lecture);
    }

    public ExporterRapportGestionnaire export() {
        return new ExporterRapportGestionnaire(assemblage(), rendu, lecture);
    }

    public EvolutionCoutsGestionnaire evolution() {
        return new EvolutionCoutsGestionnaire(portee(), calcul(), horloge, lecture);
    }

    public void servir(UUID site, LocalDate jour, UUID recette, String portions) {
        production.servir(locataire, new ProductionPilotageContrat.Servi(site, jour, diner, recette, "Mets " + recette.toString()
                .substring(0, 4), new BigDecimal(portions)));
    }
}
