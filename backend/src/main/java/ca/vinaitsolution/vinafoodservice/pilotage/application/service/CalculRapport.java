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
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Faits d'un rapport sur un ensemble de sites (ADR 0128) : pertes en vigueur de chaque période, ou portions servies chiffrées pour tous
 * les sites à la fois (VF-81) aux jours de référence — version de A aux prix de A pour tous les mets, puis, en comparaison, version de B aux prix de A et
 * aux prix de B pour les mets servis en B. Toute lecture qui dépasse sa borne est refusée, jamais tronquée. Les portions servies
 * des repas dont la production est exclue des calculs (VF-39, ADR 0167) sont écartées, et leur nombre publié. Les rapports comptables
 * (achats, valeur d'inventaire, coût par convive, VF-51) sont confiés au calcul inscrit pour leur type (registre, ADR 0179).
 */
public record CalculRapport(ProductionPilotage production, CoutsPilotage couts, DonneesExclues exclusions,
                            Map<TypeRapport, CalculFaits> comptables) {

    public CalculRapport {
        Objects.requireNonNull(production, "production");
        Objects.requireNonNull(couts, "couts");
        Objects.requireNonNull(exclusions, "exclusions");
        comptables = Map.copyOf(comptables);
    }

    /** Calcul des seuls rapports de la production (portions servies, pertes). */
    public CalculRapport(ProductionPilotage production, CoutsPilotage couts, DonneesExclues exclusions) {
        this(production, couts, exclusions, Map.of());
    }

    /**
     * Faits du rapport ; nombre de repas dont la production, exclue des calculs, a été écartée ; nombre de jours de site comptés en
     * présences prévues faute de présences réelles (coût par convive, ADR 0179).
     */
    public record Faits(List<FaitRapport> faits, int repasExclus, int joursEstimes) {

        public Faits {
            faits = List.copyOf(faits);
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
     * Faits et repas écartés (seul un rapport des portions servies en écarte).
     *
     * @throws IllegalStateException pour un rapport comptable sans calcul inscrit (assemblage incomplet)
     */
    public Faits expliques(LocataireId locataire, ParametresRapport parametres, Set<UUID> sites, LocalDate aujourdhui) {
        if (!parametres.rapport().litLaProduction()) {
            return Optional.ofNullable(comptables.get(parametres.rapport()))
                    .orElseThrow(() -> new IllegalStateException("Aucun calcul inscrit pour le rapport " + parametres.rapport()))
                    .expliques(locataire, parametres, sites, aujourdhui);
        }
        if (parametres.rapport().estAttribuable()) {
            Set<CriteresFenetre.RepasExclu> exclusA = exclus(locataire, sites, parametres.a());
            Set<CriteresFenetre.RepasExclu> exclusB = parametres.b().map(periode -> exclus(locataire, sites, periode)).orElse(Set.of());
            return new Faits(servis(locataire, parametres, new Exclus(sites, exclusA, exclusB), Jours.de(parametres, aujourdhui)),
                    exclusA.size() + exclusB.size());
        }
        Stream<FaitRapport> a = pertes(locataire, sites, parametres.a(), false);
        Stream<FaitRapport> b = parametres.b().map(periode -> pertes(locataire, sites, periode, true)).orElseGet(Stream::empty);
        return new Faits(Stream.concat(a, b).toList(), 0);
    }

    /** Sites lus et repas exclus de chaque période. */
    private record Exclus(Set<UUID> sites, Set<CriteresFenetre.RepasExclu> a, Set<CriteresFenetre.RepasExclu> b) {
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

    private Stream<FaitRapport> pertes(LocataireId locataire, Set<UUID> sites, Periode periode, boolean enB) {
        return borne(production.pertes(locataire, new CriteresFenetre(sites, periode))).stream()
                .map(perte -> fait(perte, enB));
    }

    private static FaitRapport fait(PerteObjetVue perte, boolean enB) {
        return new FaitRapport(new FaitRapport.Origine(perte.siteId(), perte.typeRepasId(), perte.objetId()), perte.nom(),
                perte.pertes().contribution(enB));
    }

    private List<FaitRapport> servis(LocataireId locataire, ParametresRapport parametres, Exclus lus, Jours jours) {
        Map<FaitRapport.Origine, Servi> servis = new LinkedHashMap<>();
        borne(production.servis(locataire, new CriteresFenetre(lus.sites(), parametres.a(), lus.a())))
                .forEach(mets -> servis.merge(origine(mets), new Servi(mets.portions(), BigDecimal.ZERO, mets.nom()), Servi::plus));
        parametres.b().ifPresent(periode -> borne(production.servis(locataire, new CriteresFenetre(lus.sites(), periode, lus.b())))
                .forEach(mets -> servis.merge(origine(mets), new Servi(BigDecimal.ZERO, mets.portions(), mets.nom()), Servi::plus)));
        return chiffrer(locataire, servis, jours);
    }

    /**
     * Chiffre les mets servis de tous les sites en trois lectures au plus (VF-81, ADR 0163) : version de A aux prix de A pour tous les
     * mets, puis, s'il y a des mets servis en B, version de B aux prix de A et aux prix de B pour ceux-là. Les faits sont rendus
     * site par site, dans l'ordre de première lecture.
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
