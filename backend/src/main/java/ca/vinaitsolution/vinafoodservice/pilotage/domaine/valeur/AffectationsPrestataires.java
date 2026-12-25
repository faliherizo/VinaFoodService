package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Affectations datées des prestataires aux sites, lues une fois pour un rapport (VF-98, ADR 0207). Elles découpent une période en
 * tranches : pour chaque site, la période est coupée à chaque début et à chaque fin d'affectation qu'elle contient, les jours contigus
 * d'un même prestataire (ou sans prestataire) sont fusionnés, puis les sites qui ont les mêmes jours forment une tranche. Deux
 * affectations qui se chevauchent : celle qui a commencé le plus tard l'emporte.
 */
public record AffectationsPrestataires(List<AffectationPrestataire> affectations) {

    /** Tranches au plus par période ; au-delà, le rapport est refusé plutôt que lu par des dizaines de requêtes. */
    public static final int TRANCHES_MAX = 48;

    public AffectationsPrestataires {
        affectations = List.copyOf(affectations);
    }

    /** Jours contigus d'un site et leur prestataire (vide : aucun). */
    private record Segment(LocalDate debut, LocalDate fin, Optional<UUID> prestataire) {
    }

    /**
     * Tranches de la période sur ces sites, triées par premier jour, restreintes à la part de la personne : le site entier voit tous les
     * jours ; un prestataire, ceux où il dessert le site ; aucune part, aucun jour.
     *
     * @throws RapportTropVaste au-delà de {@value #TRANCHES_MAX} tranches
     */
    public List<Tranche> tranches(Periode periode, Set<UUID> sites, PartBudget part) {
        Map<Periode, Set<UUID>> sitesParJours = new TreeMap<>(Comparator.comparing(Periode::debut).thenComparing(Periode::fin));
        Map<Periode, Map<UUID, UUID>> prestataires = new HashMap<>();
        sites.forEach(site -> segments(periode, site).stream().filter(segment -> visible(part, segment.prestataire())).forEach(segment -> {
            Periode jours = new Periode(segment.debut(), segment.fin());
            sitesParJours.computeIfAbsent(jours, cle -> new LinkedHashSet<>()).add(site);
            segment.prestataire().ifPresent(prestataire -> prestataires.computeIfAbsent(jours, cle -> new HashMap<>()).put(site,
                    prestataire));
        }));
        if (sitesParJours.size() > TRANCHES_MAX) {
            throw new RapportTropVaste();
        }
        return sitesParJours.entrySet().stream().map(entree -> new Tranche(entree.getKey(), entree.getValue(),
                prestataires.getOrDefault(entree.getKey(), Map.of()))).toList();
    }

    private static boolean visible(PartBudget part, Optional<UUID> prestataire) {
        return part instanceof PartBudget.SiteEntier || prestataire.filter(part::voit).isPresent();
    }

    private List<Segment> segments(Periode periode, UUID site) {
        List<AffectationPrestataire> duSite = affectations.stream().filter(affectation -> affectation.site().equals(site)).toList();
        TreeSet<LocalDate> coupures = new TreeSet<>(List.of(periode.debut()));
        duSite.forEach(affectation -> {
            coupures.add(affectation.debut());
            affectation.fin().ifPresent(coupures::add);
        });
        List<LocalDate> debuts = coupures.subSet(periode.debut(), true, periode.fin(), true).stream().toList();
        List<Segment> segments = new ArrayList<>();
        for (int rang = 0; rang < debuts.size(); rang++) {
            LocalDate debut = debuts.get(rang);
            LocalDate fin = rang + 1 < debuts.size() ? debuts.get(rang + 1).minusDays(1) : periode.fin();
            Optional<UUID> prestataire = prestataire(duSite, debut);
            int dernier = segments.size() - 1;
            if (dernier >= 0 && segments.get(dernier).prestataire().equals(prestataire)) {
                segments.set(dernier, new Segment(segments.get(dernier).debut(), fin, prestataire));
            } else {
                segments.add(new Segment(debut, fin, prestataire));
            }
        }
        return segments;
    }

    private static Optional<UUID> prestataire(List<AffectationPrestataire> duSite, LocalDate jour) {
        return duSite.stream().filter(affectation -> affectation.couvre(jour)).max(Comparator.comparing(AffectationPrestataire::debut))
                .map(AffectationPrestataire::prestataire);
    }
}
