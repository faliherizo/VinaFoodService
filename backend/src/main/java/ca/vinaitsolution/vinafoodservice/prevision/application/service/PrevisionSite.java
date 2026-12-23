package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.PrevoirPresencesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PrevisionPresencesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Prévision des présences d'un site sur une période bornée par l'appelant (VF-16, CA-5 à CA-9) : la stratégie choisie par le tenant,
 * appliquée à chaque repas d'un type désigné en vigueur. Sans portée d'utilisateur : l'écran la vérifie avant (gestionnaire de
 * requête), le port publié laisse son lecteur la vérifier (VF-09).
 */
public class PrevisionSite {

    private final SourcesPrevision sources;
    private final TypesPrevision types;
    private final PolitiquesPrevision strategies;
    private final Horloge horloge;

    public PrevisionSite(SourcesPrevision sources, TypesPrevision types, PolitiquesPrevision strategies, Horloge horloge) {
        this.sources = sources;
        this.types = types;
        this.strategies = strategies;
        this.horloge = horloge;
    }

    /** Sites prévus ensemble, sur la même période (VF-81). */
    public record Sites(LocataireId locataire, Set<SiteId> sites, LocalDate du, LocalDate au) {

        /** Borne de la lecture composée (ADR 0050, 0163) : les présences réelles se lisent jusqu'à 25 000 lignes par site. */
        public static final int SITES_MAX = 200;

        public Sites {
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(sites, "sites");
            if (sites.size() > SITES_MAX) {
                throw new IllegalArgumentException("au plus " + SITES_MAX + " sites par prévision");
            }
            sites = Set.copyOf(sites);
            Objects.requireNonNull(du, "du");
            Objects.requireNonNull(au, "au");
        }
    }

    public PrevisionPresencesVue prevoir(PrevoirPresencesRequete requete) {
        return prevoirSites(new Sites(requete.locataire(), Set.of(requete.site()), requete.du(), requete.au())).get(requete.site());
    }

    /**
     * Prévision de plusieurs sites sur la même période (VF-81, ADR 0163) : paramètres et types de repas lus une fois, données des
     * sites lues une fois pour tous ({@link CalculPrevisions#chargerSites}), puis la stratégie appliquée site par site. Chaque site
     * demandé a sa prévision.
     */
    public Map<SiteId, PrevisionPresencesVue> prevoirSites(Sites demande) {
        ParametresPrevision parametres = sources.parametres().charger(demande.locataire())
                .orElseGet(() -> ParametresPrevision.parDefaut(demande.locataire()));
        String strategie = parametres.reglage().strategie().code();
        long version = parametres.revision().version().numero();
        Optional<List<TypePrevisionVue>> repas = types.types(demande.locataire(), TypesPrevision.ROLE_REPAS);
        if (repas.isEmpty()) {
            return demande.sites().stream().collect(Collectors.toMap(Function.identity(),
                    site -> new PrevisionPresencesVue(strategie, version, false, List.of())));
        }
        List<TypePrevisionVue> enVigueur = repas.get().stream().filter(TypePrevisionVue::estEnVigueur).toList();
        PolitiquePrevision politique = strategies.strategie(parametres.reglage().strategie());
        Map<SiteId, PrevisionPresencesVue> previsions = new LinkedHashMap<>();
        CalculPrevisions.chargerSites(sources, demande, parametres.reglage(), horloge).forEach((site, calcul) -> previsions.put(site,
                new PrevisionPresencesVue(strategie, version, true, calcul.lignes(politique, enVigueur))));
        return previsions;
    }
}
