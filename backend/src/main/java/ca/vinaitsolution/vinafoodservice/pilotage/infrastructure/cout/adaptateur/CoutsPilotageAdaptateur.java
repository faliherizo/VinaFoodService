package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.cout.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsHistoriques;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutPublieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CoutsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CoutUnitaire;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Coûts datés publiés par le coût de revient, demandés pour tous les sites à la fois (VF-81), par lots de
 * {@value CoutsPublies#RECETTES_MAX} recettes distinctes et de {@value CoutsHistoriques#SITES_MAX} sites : le nombre d'appels ne dépend
 * que du nombre de recettes et de sites au-delà de ces bornes.
 */
@Component
public class CoutsPilotageAdaptateur implements CoutsPilotage {

    private final CoutsHistoriques couts;

    public CoutsPilotageAdaptateur(CoutsHistoriques couts) {
        this.couts = couts;
    }

    @Override
    public Map<UUID, Map<UUID, CoutUnitaire>> couts(LocataireId locataire, Demande demande) {
        List<UUID> recettes = demande.recettes().values().stream().flatMap(Set::stream).distinct().sorted().toList();
        List<UUID> sites = demande.recettes().keySet().stream().sorted().toList();
        Map<UUID, Map<UUID, CoutUnitaire>> chiffres = new HashMap<>();
        for (int debut = 0; debut < recettes.size(); debut += CoutsPublies.RECETTES_MAX) {
            Set<UUID> lot = Set.copyOf(recettes.subList(debut, Math.min(debut + CoutsPublies.RECETTES_MAX, recettes.size())));
            for (int premier = 0; premier < sites.size(); premier += CoutsHistoriques.SITES_MAX) {
                Map<UUID, Set<UUID>> parSite = new LinkedHashMap<>();
                sites.subList(premier, Math.min(premier + CoutsHistoriques.SITES_MAX, sites.size())).forEach(site -> parSite.put(site,
                        demande.recettes().get(site).stream().filter(lot::contains).collect(Collectors.toSet())));
                couts.coutsDesSites(locataire, new CoutsHistoriques.DemandeSites(demande.jourVersion(), demande.jourPrix(), parSite))
                        .forEach((site, lus) -> lus.forEach(cout -> chiffres.computeIfAbsent(site, cle -> new HashMap<>())
                                .put(cout.recetteId(), unitaire(cout))));
            }
        }
        return chiffres;
    }

    static CoutUnitaire unitaire(CoutPublieVue cout) {
        return new CoutUnitaire(cout.coutParPortion(), cout.estPartiel());
    }
}
