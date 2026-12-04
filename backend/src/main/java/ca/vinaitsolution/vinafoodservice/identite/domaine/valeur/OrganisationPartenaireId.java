package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.UUID;

/** Organisation partenaire (prestataire ou fournisseur) du module organisation, désignée sans en dépendre (ADR 0101). */
public record OrganisationPartenaireId(UUID valeur) {

    public static final String CHAMP = "partenaireId";
    static final String REQUISE = "identite.organisation.requise";

    public OrganisationPartenaireId {
        if (valeur == null) {
            throw ValidationEchouee.surLeChamp(CHAMP, REQUISE);
        }
    }
}
