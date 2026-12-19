package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.DonneesExclues;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PortionsServies;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PortionServieVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.PresenceReelleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ConsommationObservee;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetreQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Consommation observée d'un repas d'un site (VF-18) : sur la fenêtre du tenant, qui s'achève la veille du jour visé (ou hier pour
 * un jour futur), les services du même type de repas où une présence réelle non nulle (VF-16) et des portions servies (VF-13) sont
 * saisies ; toutes les portions servies du repas comptent. Un service dont la présence ou la production est exclue des calculs (VF-39)
 * est écarté, et compté.
 */
public final class ConsommationRepas {

    private ConsommationRepas() {
    }

    /** Le repas observé : tenant, site, type, et la fenêtre. */
    public record Cible(LocataireId locataire, SiteId site, TypeRepasId typeRepas, FenetreQuantites fenetre) {
    }

    /** Consommation observée et nombre de services écartés parce qu'exclus des calculs. */
    public record Observee(ConsommationObservee consommation, int ecartes) {
    }

    /** Ports lus : portions servies, présences réelles, données exclues des calculs. */
    public record Lectures(PortionsServies portions, PresenceReelleRepository reelles, DonneesExclues exclusions) {
    }

    public static Observee observer(Lectures lectures, Cible cible, LocalDate fin) {
        LocalDate debut = fin.minusDays(cible.fenetre().valeur() - 1L);
        ExclusionsRepas exclusions = ExclusionsRepas.lire(lectures.exclusions(), new ExclusionsRepas.Cible(cible.locataire(),
                cible.site()), debut, fin);
        PortionsServies portions = lectures.portions();
        PresenceReelleRepository reelles = lectures.reelles();
        Map<LocalDate, Integer> presents = reelles.duSite(cible.locataire(), cible.site(), debut, fin).stream()
                .filter(presence -> presence.repas().type().equals(cible.typeRepas()) && presence.nombre().valeur() > 0)
                .collect(Collectors.toMap(presence -> presence.repas().jour(), ConsommationRepas::nombre));
        Map<LocalDate, BigDecimal> servies = portions.servies(cible.locataire(), new PortionsServies.Demande(cible.site(), debut, fin,
                Set.of(cible.typeRepas()))).stream().collect(Collectors.toMap(PortionServieVue::jour, PortionServieVue::servies,
                BigDecimal::add));
        List<LocalDate> communs = servies.keySet().stream().filter(presents::containsKey).toList();
        List<LocalDate> observes = communs.stream().filter(jour -> !exclusions.presenceExclue(jour, cible.typeRepas().valeur())
                && !exclusions.productionExclue(jour, cible.typeRepas().valeur())).toList();
        return new Observee(new ConsommationObservee(observes.stream().map(servies::get).reduce(BigDecimal.ZERO, BigDecimal::add),
                observes.stream().mapToInt(presents::get).sum(), observes.size()), communs.size() - observes.size());
    }

    private static int nombre(PresenceReelle presence) {
        return presence.nombre().valeur();
    }
}
