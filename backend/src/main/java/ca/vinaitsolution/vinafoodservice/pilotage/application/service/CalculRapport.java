package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Faits d'un rapport sur un ensemble de sites (ADR 0128) : pertes en vigueur de chaque période, ou portions servies chiffrées site par
 * site aux jours de référence — version de A aux prix de A pour tous les mets, puis, en comparaison, version de B aux prix de A et
 * aux prix de B pour les mets servis en B. Toute lecture qui dépasse sa borne est refusée, jamais tronquée.
 */
public record CalculRapport(ProductionPilotage production, CoutsPilotage couts) {

    public CalculRapport {
        Objects.requireNonNull(production, "production");
        Objects.requireNonNull(couts, "couts");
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
        if (parametres.rapport().estAttribuable()) {
            return servis(locataire, parametres, sites, Jours.de(parametres, aujourdhui));
        }
        Stream<FaitRapport> a = pertes(locataire, sites, parametres.a(), false);
        Stream<FaitRapport> b = parametres.b().map(periode -> pertes(locataire, sites, periode, true)).orElseGet(Stream::empty);
        return Stream.concat(a, b).toList();
    }

    private Stream<FaitRapport> pertes(LocataireId locataire, Set<UUID> sites, Periode periode, boolean enB) {
        return borne(production.pertes(locataire, new CriteresFenetre(sites, periode))).stream()
                .map(perte -> fait(perte, enB));
    }

    private static FaitRapport fait(PerteObjetVue perte, boolean enB) {
        return new FaitRapport(new FaitRapport.Origine(perte.siteId(), perte.typeRepasId(), perte.objetId()), perte.nom(),
                perte.pertes().contribution(enB));
    }

    private List<FaitRapport> servis(LocataireId locataire, ParametresRapport parametres, Set<UUID> sites, Jours jours) {
        Map<FaitRapport.Origine, Servi> servis = new LinkedHashMap<>();
        borne(production.servis(locataire, new CriteresFenetre(sites, parametres.a())))
                .forEach(mets -> servis.merge(origine(mets), new Servi(mets.portions(), BigDecimal.ZERO, mets.nom()), Servi::plus));
        parametres.b().ifPresent(periode -> borne(production.servis(locataire, new CriteresFenetre(sites, periode)))
                .forEach(mets -> servis.merge(origine(mets), new Servi(BigDecimal.ZERO, mets.portions(), mets.nom()), Servi::plus)));
        return servis.entrySet().stream()
                .collect(Collectors.groupingBy(entree -> entree.getKey().siteId(), LinkedHashMap::new,
                        Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (premier, second) -> premier, LinkedHashMap::new)))
                .entrySet().stream().flatMap(site -> chiffrer(locataire, site.getKey(), site.getValue(), jours).stream()).toList();
    }

    private List<FaitRapport> chiffrer(LocataireId locataire, UUID site, Map<FaitRapport.Origine, Servi> servis, Jours jours) {
        Set<UUID> tous = servis.keySet().stream().map(FaitRapport.Origine::objetId).collect(Collectors.toSet());
        Set<UUID> servisEnB = servis.entrySet().stream().filter(entree -> entree.getValue().b().signum() > 0)
                .map(entree -> entree.getKey().objetId()).collect(Collectors.toSet());
        Map<UUID, CoutUnitaire> aa = couts.couts(locataire, new CoutsPilotage.Demande(site, jours.a(), jours.a(), tous));
        Map<UUID, CoutUnitaire> ba = jours.b().filter(jour -> !servisEnB.isEmpty())
                .map(jour -> couts.couts(locataire, new CoutsPilotage.Demande(site, jour, jours.a(), servisEnB))).orElse(Map.of());
        Map<UUID, CoutUnitaire> bb = jours.b().filter(jour -> !servisEnB.isEmpty())
                .map(jour -> couts.couts(locataire, new CoutsPilotage.Demande(site, jour, jour, servisEnB))).orElse(Map.of());
        return servis.entrySet().stream().map(entree -> new FaitRapport(entree.getKey(), entree.getValue().nom(),
                new FaitServi(entree.getValue().a(), entree.getValue().b(), new CoutsUnitaires(cout(aa, entree.getKey()),
                        cout(ba, entree.getKey()), cout(bb, entree.getKey()))).contribution())).toList();
    }

    private static Optional<CoutUnitaire> cout(Map<UUID, CoutUnitaire> couts, FaitRapport.Origine origine) {
        return Optional.ofNullable(couts.get(origine.objetId()));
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
