package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutVariantePublieVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.DemandeDeCoutTropVaste;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Port publié par le coût de revient (VF-89, ADR 0204) : le coût des variantes servies par un menu, relues sur la version active de
 * chaque recette et chiffrées comme la fiche (VF-88) et le coût des recettes (ADR 0116) — fournisseurs du site à la date, offre la
 * moins chère, un seul arrondi. Aucune portée d'utilisateur n'est appliquée : le lecteur exige {@link CoutsPublies#PERMISSION_LECTURE}
 * sur le site avant d'exposer un montant.
 */
public interface CoutsVariantesPublies {

    /**
     * Une réponse par variante demandée, dans l'ordre. Une variante que la version active ne prévoit plus, ou une recette sans version
     * active, n'a pas de coût (jamais 0 $) et dit pourquoi.
     */
    List<CoutVariantePublieVue> variantes(LocataireId locataire, Demande demande);

    /**
     * Site, date des prix et variantes à chiffrer (au plus {@value CoutsPublies#RECETTES_MAX}).
     *
     * @throws DemandeDeCoutTropVaste au-delà : refus explicite, jamais une demande tronquée
     */
    record Demande(UUID site, LocalDate jour, List<Variante> variantes) {

        public Demande {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(jour, "jour");
            variantes = List.copyOf(variantes);
            if (variantes.size() > CoutsPublies.RECETTES_MAX) {
                throw new DemandeDeCoutTropVaste();
            }
        }
    }

    /** Recette et denrée retenue par rang d'ingrédient (à partir de 1), appliquées à sa version active. */
    record Variante(UUID recette, Map<Integer, UUID> choix) {

        public Variante {
            Objects.requireNonNull(recette, "recette");
            choix = Map.copyOf(choix);
        }
    }
}
