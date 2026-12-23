package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.PresenceReelleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Doublure en mémoire des présences réelles (VF-16) : une par repas, la saisie d'un repas déjà saisi le corrige. */
public final class PresencesReellesMemoire implements PresenceReelleRepository {

    private final List<PresenceReelle> presences = new ArrayList<>();

    @Override
    public Optional<PresenceReelle> duRepas(LocataireId locataire, PresenceReelle.Repas repas) {
        return presences.stream().filter(presence -> presence.locataire().equals(locataire) && presence.repas().equals(repas))
                .findFirst();
    }

    @Override
    public void enregistrer(PresenceReelle presence) {
        PresenceReelle retenue = duRepas(presence.locataire(), presence.repas())
                .map(existante -> new PresenceReelle(existante.id(), presence.locataire(), presence.repas(), presence.nombre(),
                        presence.saisie()))
                .orElse(presence);
        presences.removeIf(existante -> existante.id().equals(retenue.id()));
        presences.add(retenue);
    }

    @Override
    public List<PresenceReelle> duSite(LocataireId locataire, SiteId site, LocalDate du, LocalDate au) {
        return presences.stream().filter(presence -> presence.locataire().equals(locataire) && presence.repas().site().equals(site)
                        && !presence.repas().jour().isBefore(du) && !presence.repas().jour().isAfter(au))
                .sorted(Comparator.comparing(presence -> presence.repas().jour())).toList();
    }

    @Override
    public List<PresenceReelle> desSites(LocataireId locataire, Set<SiteId> sites, LocalDate du, LocalDate au) {
        return sites.stream().flatMap(site -> duSite(locataire, site, du, au).stream()).toList();
    }
}
