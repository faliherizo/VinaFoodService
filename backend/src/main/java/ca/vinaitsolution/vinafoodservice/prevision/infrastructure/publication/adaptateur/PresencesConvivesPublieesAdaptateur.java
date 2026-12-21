package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PresencesConvivesPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesConvivesPublieesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.service.ConvivesSite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot.CeduleDepot;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot.PresenceReelleDepot;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.enregistrement.CeduleEffectifEnregistrement;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.enregistrement.PresencesJourEnregistrement;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.mappeur.PrevisionPersistanceMappeur;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implémente le port publié : une requête des présences réelles sommées par site et par jour, une des cédules des sites avec l'effectif
 * de leur contingent, puis le décompte du domaine ({@link ConvivesSite}) site par site, en mémoire. Les repas offerts chaque jour sont
 * les types de repas en vigueur du catalogue désigné. Requêtes en HQL (ADR 0189) ; la RLS isole le tenant, elles le filtrent
 * aussi.
 */
@Component
public class PresencesConvivesPublieesAdaptateur implements PresencesConvivesPubliees {

    private final PresenceReelleDepot presences;
    private final CeduleDepot cedules;
    private final PorteeLocataire portee;
    private final TypesPrevision types;

    public PresencesConvivesPublieesAdaptateur(PresenceReelleDepot presences, CeduleDepot cedules, PorteeLocataire portee,
                                               TypesPrevision types) {
        this.presences = presences;
        this.cedules = cedules;
        this.portee = portee;
        this.types = types;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; ≤ 366 jours ; une requête des présences réelles, une des cédules")
    public Map<UUID, PresencesConvivesPublieesVue> presences(LocataireId locataire, Demande demande) {
        verifier(demande);
        if (demande.sites().isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        Map<UUID, Map<LocalDate, Integer>> reelles = presences.sommesParJour(locataire.valeur(),
                        new PresenceReelleDepot.FenetreSites(demande.sites(), demande.du(), demande.au())).stream()
                .collect(Collectors.groupingBy(PresencesJourEnregistrement::siteId, Collectors.toMap(PresencesJourEnregistrement::jour,
                        jour -> Math.toIntExact(jour.nombre()))));
        Map<UUID, List<CeduleEffectifEnregistrement>> parCedule = cedules.desSites(locataire.valeur(), demande.sites(), demande.au())
                .stream().collect(Collectors.groupingBy(lue -> lue.cedule().siteId()));
        int repas = repasOfferts(locataire);
        Set<UUID> sites = new LinkedHashSet<>(reelles.keySet());
        sites.addAll(parCedule.keySet());
        Map<UUID, PresencesConvivesPublieesVue> parSite = new LinkedHashMap<>();
        sites.forEach(site -> parSite.put(site, decompte(parCedule.getOrDefault(site, List.of()), repas, demande,
                reelles.getOrDefault(site, Map.of()))));
        return parSite;
    }

    private static void verifier(Demande demande) {
        if (demande.sites().size() > SITES_MAX) {
            throw new IllegalArgumentException("au plus " + SITES_MAX + " sites par lecture des présences");
        }
        if (demande.au().isBefore(demande.du()) || ChronoUnit.DAYS.between(demande.du(), demande.au()) >= JOURS_MAXIMUM) {
            throw new IllegalArgumentException("une période de 1 à " + JOURS_MAXIMUM + " jours");
        }
    }

    private static PresencesConvivesPublieesVue decompte(List<CeduleEffectifEnregistrement> lues, int repas, Demande demande,
                                                         Map<LocalDate, Integer> reelles) {
        Map<ContingentId, Integer> effectifs = new HashMap<>();
        lues.forEach(lue -> effectifs.put(new ContingentId(lue.cedule().contingentId()), lue.effectif()));
        ConvivesSite.Decompte decompte = new ConvivesSite(lues.stream()
                .map(lue -> PrevisionPersistanceMappeur.cedule(lue.cedule())).toList(), effectifs, repas)
                .decompter(demande.du(), demande.au(), reelles);
        return new PresencesConvivesPublieesVue(decompte.reelles(), decompte.prevues(), decompte.joursPrevus());
    }

    private int repasOfferts(LocataireId locataire) {
        return (int) types.types(locataire, TypesPrevision.ROLE_REPAS).orElse(List.of()).stream()
                .filter(TypePrevisionVue::estEnVigueur).count();
    }
}
