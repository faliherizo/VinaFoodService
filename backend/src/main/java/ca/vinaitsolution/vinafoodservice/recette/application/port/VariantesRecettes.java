package ca.vinaitsolution.vinafoodservice.recette.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Port publié par le bottin (VF-88, EF-02, ADR 0115) : la composition <strong>effective</strong> d'une version quand des composantes
 * substituables sont choisies — la même que celle dont la fiche calcule quantités, allergènes et valeur nutritive. Rien n'est
 * enregistré : la variante est une lecture.
 */
public interface VariantesRecettes {

    /**
     * Composition de la version demandée où chaque rang choisi prend sa denrée (la prévue ou l'un de ses substituts, avec sa propre
     * quantité) ; aucun choix : la composition prévue. Vide si la recette ou la version est inconnue ou d'un autre tenant, et pour qui
     * ne lit pas le bottin (portée du bottin, avant toute validation des choix).
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur {@code substitution} si un rang n'existe
     *         pas dans la version ({@code recette.substitution.rang-invalide}) ou si une denrée n'est ni prévue ni substitut de son rang
     *         ({@code recette.substitution.non-prevue})
     */
    Optional<CompositionRecetteVue> variante(LocataireId locataire, Demande demande);

    /** Recette, numéro de version et denrée retenue par rang d'ingrédient (à partir de 1 ; aucun choix : la composition prévue). */
    record Demande(UUID recette, int numero, Map<Integer, UUID> choix) {

        public Demande {
            Objects.requireNonNull(recette, "recette");
            choix = Map.copyOf(choix);
        }
    }
}
