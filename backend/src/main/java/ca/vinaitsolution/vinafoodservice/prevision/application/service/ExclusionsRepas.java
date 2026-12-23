package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.DonneesExclues;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.DonneeExclueVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Repas d'un site dont la présence réelle ou la production est exclue des calculs par le traitement d'une anomalie (EF-63, VF-39,
 * ADR 0167), lus une fois pour une période : la prévision, la popularité et la consommation observée les écartent, et publient
 * combien elles en ont écarté (ADR 0104).
 */
public final class ExclusionsRepas {

    private static final ExclusionsRepas AUCUNE = new ExclusionsRepas(Set.of(), Set.of());

    private final Set<Repas> presences;
    private final Set<Repas> productions;

    /** Repas d'un type à un jour. */
    public record Repas(LocalDate jour, UUID type) {

        public Repas {
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(type, "type");
        }
    }

    private ExclusionsRepas(Set<Repas> presences, Set<Repas> productions) {
        this.presences = Set.copyOf(presences);
        this.productions = Set.copyOf(productions);
    }

    public static ExclusionsRepas aucune() {
        return AUCUNE;
    }

    /** Tenant et site lus. */
    public record Cible(LocataireId locataire, SiteId site) {

        public Cible {
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(site, "site");
        }
    }

    /** Exclusions du site sur la période, bornes incluses ; aucune pour une période vide. */
    public static ExclusionsRepas lire(DonneesExclues exclusions, Cible cible, LocalDate du, LocalDate au) {
        if (au.isBefore(du)) {
            return AUCUNE;
        }
        Set<DonneeExclueVue> lues = Set.copyOf(exclusions.exclues(cible.locataire(),
                new DonneesExclues.Demande(Set.of(cible.site().valeur()), du, au)));
        return new ExclusionsRepas(repas(lues, DonneeExclueVue.Nature.PRESENCE), repas(lues, DonneeExclueVue.Nature.PRODUCTION));
    }

    /** Tenant et sites lus. */
    public record Cibles(LocataireId locataire, Set<SiteId> sites) {

        public Cibles {
            Objects.requireNonNull(locataire, "locataire");
            sites = Set.copyOf(sites);
        }
    }

    /**
     * Exclusions de chacun de ces sites sur la période, bornes incluses, lues en une fois (VF-81) ; un site sans exclusion est absent,
     * aucune lecture pour une période vide ou sans site.
     */
    public static Map<SiteId, ExclusionsRepas> lireSites(DonneesExclues exclusions, Cibles cibles, LocalDate du, LocalDate au) {
        if (au.isBefore(du) || cibles.sites().isEmpty()) {
            return Map.of();
        }
        return exclusions.exclues(cibles.locataire(), new DonneesExclues.Demande(cibles.sites().stream().map(SiteId::valeur)
                        .collect(Collectors.toSet()), du, au)).stream()
                .collect(Collectors.groupingBy(donnee -> new SiteId(donnee.site()), Collectors.toSet())).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entree -> new ExclusionsRepas(
                        repas(entree.getValue(), DonneeExclueVue.Nature.PRESENCE),
                        repas(entree.getValue(), DonneeExclueVue.Nature.PRODUCTION))));
    }

    private static Set<Repas> repas(Set<DonneeExclueVue> lues, DonneeExclueVue.Nature nature) {
        return lues.stream().filter(donnee -> donnee.nature() == nature).map(donnee -> new Repas(donnee.jour(), donnee.typeRepas()))
                .collect(Collectors.toSet());
    }

    public boolean presenceExclue(LocalDate jour, UUID type) {
        return presences.contains(new Repas(jour, type));
    }

    public boolean productionExclue(LocalDate jour, UUID type) {
        return productions.contains(new Repas(jour, type));
    }
}
