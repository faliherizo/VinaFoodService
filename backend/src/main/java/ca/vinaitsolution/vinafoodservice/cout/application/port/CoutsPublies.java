package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutPublieVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.DemandeDeCoutTropVaste;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par le coût de revient (VF-08, ADR 0121) : le coût par portion et l'intervalle de chaque recette active demandée, au
 * site et à la date des prix, calculés à la lecture comme l'écran du coût (ADR 0116). Aucune portée d'utilisateur n'est appliquée :
 * le lecteur vérifie la sienne. Une recette sans version active n'est pas rendue.
 */
public interface CoutsPublies {

    /** Permission de lecture des coûts : le lecteur l'exige sur le site avant d'exposer un montant. */
    String PERMISSION_LECTURE = "cout.lire";

    /** Recettes chiffrées au plus par demande. */
    int RECETTES_MAX = 500;

    List<CoutPublieVue> couts(LocataireId locataire, Demande demande);

    /**
     * Site, date des prix et recettes à chiffrer (au plus {@value #RECETTES_MAX}).
     *
     * @throws DemandeDeCoutTropVaste au-delà de {@value #RECETTES_MAX} recettes : refus explicite, jamais une demande tronquée
     */
    record Demande(UUID site, LocalDate jour, Set<UUID> recettes) {

        public Demande {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(jour, "jour");
            recettes = Set.copyOf(recettes);
            if (recettes.size() > RECETTES_MAX) {
                throw new DemandeDeCoutTropVaste();
            }
        }
    }
}
