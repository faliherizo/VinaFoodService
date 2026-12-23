package ca.vinaitsolution.vinafoodservice.commun.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/**
 * Part du budget que la personne de la requête peut lire (ADR 0195), toujours positive : le site entier (donneur d'ordre établi :
 * permissions résolues, aucune appartenance à une organisation partenaire), la part d'un prestataire, ou aucune (fournisseur, ou
 * permissions non résolues). Aucun état n'est déduit d'une absence : {@link Aucune} ne voit rien.
 */
public sealed interface PartBudget {

    /** Le budget de ce prestataire est-il de la part ? */
    boolean voit(UUID prestataireDuBudget);

    /** Donneur d'ordre établi : tous les budgets et tout le journal des sites de sa portée. */
    record SiteEntier() implements PartBudget {

        @Override
        public boolean voit(UUID prestataireDuBudget) {
            return true;
        }
    }

    /** Personne rattachée à ce prestataire : ses budgets et les écritures que leurs périodes couvrent. */
    record DuPrestataire(UUID organisation) implements PartBudget {

        public DuPrestataire {
            Objects.requireNonNull(organisation, "organisation");
        }

        @Override
        public boolean voit(UUID prestataireDuBudget) {
            return organisation.equals(prestataireDuBudget);
        }
    }

    /** Fournisseur, ou permissions non résolues : aucun budget, aucune écriture. */
    record Aucune() implements PartBudget {

        @Override
        public boolean voit(UUID prestataireDuBudget) {
            return false;
        }
    }
}
