package ca.vinaitsolution.vinafoodservice.commun.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/**
 * Part du budget que la personne de la requête peut lire (ADR 0195, 0201) : le site entier, seulement quand elle a une appartenance
 * en vigueur au donneur d'ordre (rattachement positif) ; la part d'un prestataire ; ou aucune (fournisseur, aucune appartenance en
 * vigueur, appartenance non lue : utilisateur inconnu ou inactif, jeton de la plateforme, permissions non résolues). {@link Aucune}
 * ne voit rien. Seules quelques classes nommées créent {@link SiteEntier} (règle ArchUnit {@code siteEntierCreeParDesClassesNommees}).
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

    /** Fournisseur, aucune appartenance en vigueur, ou permissions non résolues : aucun budget, aucune écriture. */
    record Aucune() implements PartBudget {

        @Override
        public boolean voit(UUID prestataireDuBudget) {
            return false;
        }
    }
}
