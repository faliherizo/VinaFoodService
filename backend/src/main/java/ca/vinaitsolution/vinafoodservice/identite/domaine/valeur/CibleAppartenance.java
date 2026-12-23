package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.util.Objects;

/**
 * Organisation pour laquelle un utilisateur travaille (ADR 0201) : le donneur d'ordre lui-même — le tenant, désigné positivement —
 * ou une organisation partenaire (prestataire ou fournisseur, ADR 0101). Aucune valeur ne dit « aucune » : l'absence d'appartenance
 * est l'absence de cible, qui n'ouvre rien.
 */
public sealed interface CibleAppartenance {

    /** Le donneur d'ordre : seule cible qui ouvre le site entier. */
    record DonneurDOrdre() implements CibleAppartenance {
    }

    /** Une organisation partenaire du tenant, vérifiée par le module organisation. */
    record Partenaire(OrganisationPartenaireId organisation) implements CibleAppartenance {

        public Partenaire {
            Objects.requireNonNull(organisation, "organisation");
        }
    }
}
