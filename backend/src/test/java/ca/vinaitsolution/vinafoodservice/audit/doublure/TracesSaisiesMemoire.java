package ca.vinaitsolution.vinafoodservice.audit.doublure;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresSaisies;
import ca.vinaitsolution.vinafoodservice.audit.application.port.TracesSaisiesLecture;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.TracesSaisiesRepository;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TraceSaisie;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Journal des saisies en mémoire, en ajout seul : filtres et portée comme l'adaptateur (jours dans le fuseau de la plateforme),
 * de la plus récente à la plus ancienne ; une trace sans site n'est lue que sur tout le tenant.
 */
public class TracesSaisiesMemoire implements TracesSaisiesRepository, TracesSaisiesLecture {

    public static final ZoneId FUSEAU = ZoneId.of("America/Toronto");

    private final Map<LocataireId, List<TraceSaisie>> parTenant = new HashMap<>();

    @Override
    public synchronized void ajouter(LocataireId locataire, TraceSaisie trace) {
        parTenant.computeIfAbsent(locataire, cle -> new ArrayList<>()).add(trace);
    }

    @Override
    public synchronized Page<TraceSaisie> lister(LocataireId locataire, CriteresSaisies criteres, Pagination pagination) {
        List<TraceSaisie> retenues = parTenant.getOrDefault(locataire, List.of()).stream().filter(retenue(criteres))
                .sorted(Comparator.comparing((TraceSaisie trace) -> trace.signature().le()).thenComparing(TraceSaisie::id).reversed())
                .toList();
        int debut = Math.min(retenues.size(), pagination.decalage());
        return new Page<>(retenues.subList(debut, Math.min(retenues.size(), debut + pagination.taille())), pagination.page(),
                pagination.taille(), retenues.size());
    }

    private static Predicate<TraceSaisie> retenue(CriteresSaisies criteres) {
        return trace -> criteres.nature().map(trace.nature()::equals).orElse(true)
                && criteres.site().map(site -> trace.repere().site().filter(site::equals).isPresent()).orElse(true)
                && criteres.objet().map(trace.repere().objet()::equals).orElse(true)
                && criteres.debut().map(jour -> !trace.signature().le().isBefore(debutDu(jour))).orElse(true)
                && criteres.fin().map(jour -> trace.signature().le().isBefore(debutDu(jour.plusDays(1)))).orElse(true)
                && criteres.portee().map(sites -> trace.repere().site().filter(sites::contains).isPresent()).orElse(true);
    }

    private static Instant debutDu(LocalDate jour) {
        return jour.atStartOfDay(FUSEAU).toInstant();
    }

}
