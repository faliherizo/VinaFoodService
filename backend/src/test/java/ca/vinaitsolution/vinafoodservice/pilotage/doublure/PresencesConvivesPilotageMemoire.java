package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesConvivesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PresencesConvivesPilotageVue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Doublure mémoire des présences des convives (contrat {@link PresencesConvivesPilotageContrat}) : deux repas par jour, contingents
 * présents sans interruption depuis leur première arrivée.
 */
public final class PresencesConvivesPilotageMemoire implements PresencesConvivesPilotage {

    private static final int REPAS_PAR_JOUR = 2;

    private final List<Reelle> reelles = new ArrayList<>();
    private final List<Contingent> contingents = new ArrayList<>();

    private record Reelle(LocataireId locataire, UUID site, LocalDate jour, int nombre) {
    }

    private record Contingent(LocataireId locataire, UUID site, int effectif, LocalDate premiereArrivee) {
    }

    public void presenceReelle(LocataireId locataire, UUID site, LocalDate jour, int nombre) {
        reelles.add(new Reelle(locataire, site, jour, nombre));
    }

    public void cedule(LocataireId locataire, UUID site, int effectif, LocalDate premiereArrivee) {
        contingents.add(new Contingent(locataire, site, effectif, premiereArrivee));
    }

    @Override
    public Map<UUID, PresencesConvivesPilotageVue> presences(LocataireId locataire, CriteresJoursSites criteres) {
        Set<UUID> sites = new LinkedHashSet<>();
        reelles.stream().filter(reelle -> reelle.locataire().equals(locataire) && criteres.sites().contains(reelle.site())
                        && !reelle.jour().isBefore(criteres.du()) && !reelle.jour().isAfter(criteres.au()))
                .forEach(reelle -> sites.add(reelle.site()));
        contingents.stream().filter(contingent -> contingent.locataire().equals(locataire) && criteres.sites().contains(contingent.site())
                        && !contingent.premiereArrivee().isAfter(criteres.au()))
                .forEach(contingent -> sites.add(contingent.site()));
        Map<UUID, PresencesConvivesPilotageVue> parSite = new LinkedHashMap<>();
        sites.forEach(site -> parSite.put(site, decompte(locataire, site, criteres)));
        return parSite;
    }

    private PresencesConvivesPilotageVue decompte(LocataireId locataire, UUID site, CriteresJoursSites criteres) {
        long saisies = 0;
        long prevues = 0;
        int joursPrevus = 0;
        for (LocalDate jour = criteres.du(); !jour.isAfter(criteres.au()); jour = jour.plusDays(1)) {
            LocalDate ce = jour;
            List<Reelle> duJour = reelles.stream().filter(reelle -> reelle.locataire().equals(locataire) && reelle.site().equals(site)
                    && reelle.jour().equals(ce)).toList();
            if (duJour.isEmpty()) {
                prevues += (long) REPAS_PAR_JOUR * contingents.stream().filter(contingent -> contingent.locataire().equals(locataire)
                        && contingent.site().equals(site) && !contingent.premiereArrivee().isAfter(ce))
                        .mapToInt(Contingent::effectif).sum();
                joursPrevus++;
            } else {
                saisies += duJour.stream().mapToInt(Reelle::nombre).sum();
            }
        }
        return new PresencesConvivesPilotageVue(saisies, prevues, joursPrevus);
    }
}
