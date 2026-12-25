package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.DonneesExclues;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.DonneeExclueVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CoutsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ProductionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.MetsServiVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteObjetVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CoutUnitaire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CoutsUnitaires;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.FaitServi;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Tranche;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Faits d'un rapport sur un ensemble de sites (ADR 0128) : pertes en vigueur de chaque période, ou portions servies chiffrées pour tous
 * les sites à la fois (VF-81) aux jours de référence — version de A aux prix de A pour tous les mets, puis, en comparaison, version de B
 * aux prix de A et aux prix de B pour les mets servis en B. Chaque période est lue tranche par tranche de prestataire, et chaque fait
 * est attribué au prestataire en vigueur à sa date (VF-98, ADR 0207) ; sans attribution, une seule tranche par période. Toute lecture
 * qui dépasse sa borne est refusée, jamais tronquée ; une période ne rend pas plus de {@value ProductionPilotage#FAITS_MAX} faits
 * lus. Les portions servies des repas dont la production est exclue des calculs (VF-39, ADR 0167) sont écartées, et leur nombre
 * publié. Les rapports comptables (achats, valeur d'inventaire, coût par convive, VF-51) sont confiés au calcul inscrit pour leur type
 * (registre, ADR 0179).
 */
public record CalculRapport(ProductionPilotage production, CoutsPilotage couts, DonneesExclues exclusions,
                            Map<TypeRapport, CalculFaits> comptables, DecoupagePrestataires decoupage) {

    public CalculRapport {
        Objects.requireNonNull(production, "production");
        Objects.requireNonNull(couts, "couts");
        Objects.requireNonNull(exclusions, "exclusions");
        comptables = Map.copyOf(comptables);
        Objects.requireNonNull(decoupage, "decoupage");
    }

    /**
     * Faits du rapport ; nombre de repas dont la production, exclue des calculs, a été écartée ; nombre de jours de site comptés en
     * présences prévues faute de présences réelles (coût par convive, ADR 0179) ; noms des prestataires attribués et nombre de tranches
     * lues avec attribution (VF-98).
     */
    public record Faits(List<FaitRapport> faits, int repasExclus, int joursEstimes, Map<UUID, String> prestataires, int tranches) {

        public Faits {
            faits = List.copyOf(faits);
            prestataires = Map.copyOf(prestataires);
        }

        public Faits(List<FaitRapport> faits, int repasExclus, int joursEstimes) {
            this(faits, repasExclus, joursEstimes, Map.of(), 0);
        }

        public Faits(List<FaitRapport> faits, int repasExclus) {
            this(faits, repasExclus, 0);
        }
    }

    /** Jours de référence des coûts : celui de A, et celui de B en comparaison. */
    public record Jours(LocalDate a, Optional<LocalDate> b) {

        public Jours {
            Objects.requireNonNull(a, "a");
            Objects.requireNonNull(b, "b");
        }

        public static Jours de(ParametresRapport parametres, LocalDate aujourdhui) {
            return new Jours(parametres.a().dateReference(aujourdhui), parametres.b().map(periode -> periode.dateReference(aujourdhui)));
        }
    }

    public List<FaitRapport> faits(LocataireId locataire, ParametresRapport parametres, Set<UUID> sites, LocalDate aujourdhui) {
        return expliques(locataire, parametres, sites, aujourdhui).faits();
    }

    /**
     * Faits attribués, repas écartés (seul un rapport des portions servies en écarte), prestataires et tranches.
     *
     * @throws IllegalStateException pour un rapport comptable sans calcul inscrit (assemblage incomplet)
     */
    public Faits expliques(LocataireId locataire, ParametresRapport parametres, Set<UUID> sites, LocalDate aujourdhui) {
        DecoupagePrestataires.Decoupage tranches = decoupage.decouper(locataire, parametres, sites);
        Jours jours = Jours.de(parametres, aujourdhui);
        Faits lus;
        if (!parametres.rapport().litLaProduction()) {
            lus = comptables(locataire, parametres.rapport(), tranches, jours);
        } else if (parametres.rapport().estAttribuable()) {
            lus = servis(locataire, parametres, tranches, jours);
        } else {
            lus = new Faits(Stream.concat(pertes(locataire, tranches.a(), false), pertes(locataire, tranches.b(), true)).toList(), 0);
        }
        return new Faits(lus.faits(), lus.repasExclus(), lus.joursEstimes(), tranches.noms(), tranches.tranches());
    }

    private Faits comptables(LocataireId locataire, TypeRapport rapport, DecoupagePrestataires.Decoupage tranches, Jours jours) {
        CalculFaits calcul = Optional.ofNullable(comptables.get(rapport))
                .orElseThrow(() -> new IllegalStateException("Aucun calcul inscrit pour le rapport " + rapport));
        List<Faits> lus = new ArrayList<>(lire(tranches.a(),
                tranche -> calcul.lire(locataire, new LectureTranche(tranche, jours.a(), false))));
        jours.b().ifPresent(jour -> lus.addAll(lire(tranches.b(),
                tranche -> calcul.lire(locataire, new LectureTranche(tranche, jour, true)))));
        return new Faits(lus.stream().flatMap(faits -> faits.faits().stream()).toList(), 0,
                lus.stream().mapToInt(Faits::joursEstimes).sum());
    }

    /** Faits de chaque tranche, attribués au prestataire du site dans la tranche ; au plus {@value ProductionPilotage#FAITS_MAX}. */
    private static List<Faits> lire(List<Tranche> tranches, Function<Tranche, Faits> calcul) {
        List<Faits> lus = tranches.stream().map(tranche -> {
            Faits faits = calcul.apply(tranche);
            return new Faits(faits.faits().stream().map(fait -> fait.attribue(tranche.prestataire(fait.origine().siteId()))).toList(),
                    faits.repasExclus(), faits.joursEstimes());
        }).toList();
        borne(lus.stream().flatMap(faits -> faits.faits().stream()).toList());
        return lus;
    }

    private Stream<FaitRapport> pertes(LocataireId locataire, List<Tranche> tranches, boolean enB) {
        return lire(tranches, tranche -> new Faits(borne(production.pertes(locataire, new CriteresFenetre(tranche.sites(),
                tranche.periode()))).stream().map(perte -> fait(perte, enB)).toList(), 0)).stream()
                .flatMap(faits -> faits.faits().stream());
    }

    private static FaitRapport fait(PerteObjetVue perte, boolean enB) {
        return new FaitRapport(new FaitRapport.Origine(perte.siteId(), perte.typeRepasId(), perte.objetId(), Optional.empty(),
                Optional.of(perte.classement()), Optional.empty()), perte.nom(), perte.pertes().contribution(enB));
    }

    private Faits servis(LocataireId locataire, ParametresRapport parametres, DecoupagePrestataires.Decoupage tranches, Jours jours) {
        Set<UUID> sites = tranches.a().stream().flatMap(tranche -> tranche.sites().stream()).collect(Collectors.toSet());
        Set<UUID> sitesB = tranches.b().stream().flatMap(tranche -> tranche.sites().stream()).collect(Collectors.toSet());
        Set<CriteresFenetre.RepasExclu> exclusA = retenus(exclus(locataire, sites, parametres.a()), tranches.a());
        Set<CriteresFenetre.RepasExclu> exclusB = retenus(parametres.b().map(periode -> exclus(locataire, sitesB, periode))
                .orElse(Set.of()), tranches.b());
        Map<FaitRapport.Origine, Servi> servis = new LinkedHashMap<>();
        servir(locataire, tranches.a(), exclusA, false).forEach((origine, servi) -> servis.merge(origine, servi, Servi::plus));
        servir(locataire, tranches.b(), exclusB, true).forEach((origine, servi) -> servis.merge(origine, servi, Servi::plus));
        return new Faits(chiffrer(locataire, servis, jours), exclusA.size() + exclusB.size());
    }

    /** Portions servies de chaque tranche, par origine attribuée, comptées en A ou en B. */
    private Map<FaitRapport.Origine, Servi> servir(LocataireId locataire, List<Tranche> tranches, Set<CriteresFenetre.RepasExclu> exclus,
                                                   boolean enB) {
        Map<FaitRapport.Origine, Servi> servis = new LinkedHashMap<>();
        List<MetsServiVue> lus = new ArrayList<>();
        tranches.forEach(tranche -> production.servis(locataire, new CriteresFenetre(tranche.sites(), tranche.periode(),
                exclus.stream().filter(repas -> retient(tranche, repas)).collect(Collectors.toSet()))).forEach(mets -> {
                            lus.add(mets);
                            servis.merge(origine(mets).attribuee(tranche.prestataire(mets.siteId())), enB
                                    ? new Servi(BigDecimal.ZERO, mets.portions(), mets.nom())
                                    : new Servi(mets.portions(), BigDecimal.ZERO, mets.nom()), Servi::plus);
                        }));
        borne(lus);
        return servis;
    }

    /** Repas écartés des seuls jours de site retenus par une tranche : ceux d'un autre prestataire ne sont ni lus ni comptés. */
    private static Set<CriteresFenetre.RepasExclu> retenus(Set<CriteresFenetre.RepasExclu> exclus, List<Tranche> tranches) {
        return exclus.stream().filter(repas -> tranches.stream().anyMatch(tranche -> retient(tranche, repas)))
                .collect(Collectors.toSet());
    }

    private static boolean retient(Tranche tranche, CriteresFenetre.RepasExclu repas) {
        return tranche.sites().contains(repas.site()) && tranche.contient(repas.jour());
    }

    private Set<CriteresFenetre.RepasExclu> exclus(LocataireId locataire, Set<UUID> sites, Periode periode) {
        if (sites.isEmpty()) {
            return Set.of();
        }
        return exclusions.exclues(locataire, new DonneesExclues.Demande(sites, periode.debut(), periode.fin())).stream()
                .filter(donnee -> donnee.nature() == DonneeExclueVue.Nature.PRODUCTION)
                .map(donnee -> new CriteresFenetre.RepasExclu(donnee.site(), donnee.jour(), donnee.typeRepas()))
                .collect(Collectors.toSet());
    }

    /**
     * Chiffre les mets servis de tous les sites en trois lectures au plus (VF-81, ADR 0163) : version de A aux prix de A pour tous les
     * mets, puis, s'il y a des mets servis en B, version de B aux prix de A et aux prix de B pour ceux-là. Les coûts sont ceux des jours
     * de référence des périodes entières, quelle que soit la tranche (ADR 0207). Les faits sont rendus site par site, dans l'ordre de
     * première lecture.
     */
    private List<FaitRapport> chiffrer(LocataireId locataire, Map<FaitRapport.Origine, Servi> servis, Jours jours) {
        Map<UUID, Set<UUID>> tous = recettes(servis, servi -> true);
        Map<UUID, Set<UUID>> servisEnB = recettes(servis, servi -> servi.b().signum() > 0);
        Map<UUID, Map<UUID, CoutUnitaire>> aa = tous.isEmpty() ? Map.of()
                : couts.couts(locataire, new CoutsPilotage.Demande(jours.a(), jours.a(), tous));
        Map<UUID, Map<UUID, CoutUnitaire>> ba = jours.b().filter(jour -> !servisEnB.isEmpty())
                .map(jour -> couts.couts(locataire, new CoutsPilotage.Demande(jour, jours.a(), servisEnB))).orElse(Map.of());
        Map<UUID, Map<UUID, CoutUnitaire>> bb = jours.b().filter(jour -> !servisEnB.isEmpty())
                .map(jour -> couts.couts(locataire, new CoutsPilotage.Demande(jour, jour, servisEnB))).orElse(Map.of());
        return servis.entrySet().stream()
                .collect(Collectors.groupingBy(entree -> entree.getKey().siteId(), LinkedHashMap::new, Collectors.toList()))
                .values().stream().flatMap(List::stream)
                .map(entree -> new FaitRapport(entree.getKey(), entree.getValue().nom(), new FaitServi(entree.getValue().a(),
                        entree.getValue().b(), new CoutsUnitaires(cout(aa, entree.getKey()), cout(ba, entree.getKey()),
                        cout(bb, entree.getKey()))).contribution())).toList();
    }

    /** Recettes des mets retenus, regroupées par site. */
    private static Map<UUID, Set<UUID>> recettes(Map<FaitRapport.Origine, Servi> servis, Predicate<Servi> retenu) {
        return servis.entrySet().stream().filter(entree -> retenu.test(entree.getValue())).map(Map.Entry::getKey)
                .collect(Collectors.groupingBy(FaitRapport.Origine::siteId, LinkedHashMap::new,
                        Collectors.mapping(FaitRapport.Origine::objetId, Collectors.toSet())));
    }

    private static Optional<CoutUnitaire> cout(Map<UUID, Map<UUID, CoutUnitaire>> couts, FaitRapport.Origine origine) {
        return Optional.ofNullable(couts.getOrDefault(origine.siteId(), Map.of()).get(origine.objetId()));
    }

    private static FaitRapport.Origine origine(MetsServiVue mets) {
        return new FaitRapport.Origine(mets.siteId(), Optional.of(mets.typeRepasId()), mets.recetteId());
    }

    private static <T> List<T> borne(List<T> lus) {
        if (lus.size() > ProductionPilotage.FAITS_MAX) {
            throw new RapportTropVaste();
        }
        return lus;
    }

    /** Portions servies en A et en B d'une origine ; le nom retenu est le plus récent lu. */
    private record Servi(BigDecimal a, BigDecimal b, String nom) {

        Servi plus(Servi autre) {
            return new Servi(a.add(autre.a), b.add(autre.b), autre.nom);
        }
    }
}
