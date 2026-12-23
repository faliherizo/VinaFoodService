package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PrevisionsDesSitesPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PrevisionsPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.PrevoirPresencesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.PrevisionSite;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SourcesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesPublieesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PrevisionPresencesVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Implémente le port publié : la prévision de l'écran des présences (VF-16), sans la portée de l'utilisateur, réduite à sa valeur ;
 * pour plusieurs sites, la même prévision dont les sources sont lues une fois pour tous (VF-81, {@link PrevisionsDesSitesPubliees}).
 */
@Component
public class PrevisionsPublieesAdaptateur implements PrevisionsPubliees, PrevisionsDesSitesPubliees {

    private static final String AUCUNE = "";

    private final PrevisionSite prevision;

    public PrevisionsPublieesAdaptateur(SourcesPrevision sources, TypesPrevision types, PolitiquesPrevision strategies, Horloge horloge) {
        this.prevision = new PrevisionSite(sources, types, strategies, horloge);
    }

    @Override
    public PresencesPublieesVue presencesPrevues(LocataireId locataire, String site, LocalDate du, LocalDate au) {
        return site(site).filter(identifiant -> periodeValide(du, au))
                .map(identifiant -> publiee(prevision.prevoir(new PrevoirPresencesRequete(locataire, identifiant, du, au))))
                .orElseGet(() -> new PresencesPublieesVue(AUCUNE, false, List.of()));
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; ≤ 31 jours ; chaque source de la prévision lue une fois pour tous les sites")
    public Map<String, PresencesPublieesVue> presencesPrevues(LocataireId locataire, Set<String> sites, LocalDate du, LocalDate au) {
        if (sites.size() > PrevisionsDesSitesPubliees.SITES_MAX) {
            throw new IllegalArgumentException("au plus " + PrevisionsDesSitesPubliees.SITES_MAX + " sites par lecture des présences prévues");
        }
        Map<SiteId, String> lus = new LinkedHashMap<>();
        sites.forEach(texte -> site(texte).ifPresent(site -> lus.put(site, texte)));
        if (lus.isEmpty() || !periodeValide(du, au)) {
            return Map.of();
        }
        Map<String, PresencesPublieesVue> publiees = new LinkedHashMap<>();
        prevision.prevoirSites(new PrevisionSite.Sites(locataire, lus.keySet(), du, au))
                .forEach((site, prevue) -> publiees.put(lus.get(site), publiee(prevue)));
        return publiees;
    }

    private static boolean periodeValide(LocalDate du, LocalDate au) {
        return !au.isBefore(du) && ChronoUnit.DAYS.between(du, au) < JOURS_MAXIMUM;
    }

    private static PresencesPublieesVue publiee(PrevisionPresencesVue prevue) {
        return new PresencesPublieesVue(prevue.strategie(), prevue.typesRepasDesignes(), prevue.lignes().stream()
                .map(ligne -> new PresencesPublieesVue.Repas(ligne.jour(), ligne.typeRepasId(), ligne.prevision().valeur())).toList());
    }

    /** Un identifiant absent ou mal formé ne désigne aucun site (contrat du port) : vide, jamais une exception. */
    private static Optional<SiteId> site(String texte) {
        if (texte == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(new SiteId(UUID.fromString(texte)));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }
}
