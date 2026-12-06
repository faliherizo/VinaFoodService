package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusUtilisableVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par la production (VF-18) : les portions en surplus encore utilisables à un repas d'un site, additionnées par mets
 * (EF-45) — surplus inscrits au plus tard ce jour, dont la date limite n'est pas passée, hors ceux laissés par ce repas lui-même.
 * Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne. Au plus une ligne par mets demandé.
 */
public interface SurplusParMetsPublies {

    /** Mets demandés au plus par lecture. */
    int METS_MAX = 100;

    List<SurplusUtilisableVue> utilisables(LocataireId locataire, Demande demande);

    /**
     * Site, jour et type du repas à produire, et les mets visés (1 à {@value #METS_MAX}).
     *
     * @throws IllegalArgumentException au-delà de {@value #METS_MAX} mets : refus explicite, jamais une demande tronquée
     */
    record Demande(UUID site, LocalDate jour, UUID typeRepas, Set<UUID> recettes) {

        public Demande {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(typeRepas, "typeRepas");
            recettes = Set.copyOf(recettes);
            if (recettes.isEmpty() || recettes.size() > METS_MAX) {
                throw new IllegalArgumentException("De 1 à " + METS_MAX + " mets : " + recettes.size());
            }
        }
    }
}
