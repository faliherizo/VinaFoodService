package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PopulariteVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.DemandePopulariteTropVaste;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par la prévision (VF-17, EF-24) : la popularité relative prévue des choix de repas d'un site — la stratégie et les
 * paramètres du tenant, sur les services observés (production). Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la
 * sienne. Rendue dans l'ordre de la demande, une par repas demandé.
 */
public interface PopularitesPubliees {

    /** Repas estimés au plus par demande (un cycle de 62 jours × 8 types de repas). */
    int REPAS_MAX = 500;

    List<PopulariteVue> popularites(LocataireId locataire, Demande demande);

    /**
     * Site et repas à estimer.
     *
     * @throws DemandePopulariteTropVaste au-delà de {@value #REPAS_MAX} repas : refus explicite, jamais une demande tronquée
     */
    record Demande(UUID site, List<Repas> repas) {

        public Demande {
            Objects.requireNonNull(site, "site");
            repas = List.copyOf(repas);
            if (repas.size() > REPAS_MAX) {
                throw new DemandePopulariteTropVaste();
            }
        }
    }

    /** Jour de référence (saison, contingents présents), type de repas et types de plat offerts ensemble (1 à 8). */
    record Repas(LocalDate jour, UUID typeRepas, Set<UUID> typesPlat) {

        public Repas {
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(typeRepas, "typeRepas");
            typesPlat = Set.copyOf(typesPlat);
        }
    }
}
