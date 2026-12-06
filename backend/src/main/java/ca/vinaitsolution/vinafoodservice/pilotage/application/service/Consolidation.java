package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PrestatairePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Contribution;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Consolidation des faits sur un axe (EF-14) : la clé de chaque fait — sa recette ou son objet perdu, son repas, son site, le
 * prestataire du site au jour de référence affiché, ou l'organisation — et la somme exacte des contributions par clé.
 */
public record Consolidation(AxeConsolidation axe, Libelles libelles) {

    /** Noms des sites, prestataires des sites et libellés des types de repas lus pour cet axe. */
    public record Libelles(Map<UUID, String> sites, Map<UUID, PrestatairePilotageVue> prestataires, Map<UUID, String> typesRepas) {

        public Libelles {
            sites = Map.copyOf(sites);
            prestataires = Map.copyOf(prestataires);
            typesRepas = Map.copyOf(typesRepas);
        }
    }

    public Consolidation {
        Objects.requireNonNull(axe, "axe");
        Objects.requireNonNull(libelles, "libelles");
    }

    /** Lignes triées par libellé puis identifiant (voir {@link CleLigne#ORDRE}). */
    public Map<CleLigne, Contribution> consolider(List<FaitRapport> faits) {
        Map<CleLigne, Contribution> lignes = new TreeMap<>(CleLigne.ORDRE);
        faits.forEach(fait -> lignes.merge(cle(fait), fait.contribution(), Contribution::plus));
        return lignes;
    }

    CleLigne cle(FaitRapport fait) {
        UUID site = fait.origine().siteId();
        return switch (axe) {
            case RECETTE -> CleLigne.de(fait.origine().objetId(), Optional.of(fait.nom()));
            case MENU -> fait.origine().typeRepasId().map(type -> CleLigne.de(type, Optional.ofNullable(libelles.typesRepas().get(type))))
                    .orElse(CleLigne.AUCUNE);
            case SITE -> CleLigne.de(site, Optional.ofNullable(libelles.sites().get(site)));
            case PRESTATAIRE -> Optional.ofNullable(libelles.prestataires().get(site))
                    .map(prestataire -> CleLigne.de(prestataire.id(), Optional.of(prestataire.nom()))).orElse(CleLigne.AUCUNE);
            case ORGANISATION -> CleLigne.AUCUNE;
        };
    }
}
