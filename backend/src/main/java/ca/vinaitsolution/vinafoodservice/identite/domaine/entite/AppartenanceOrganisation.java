package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Objects;

/**
 * Un utilisateur travaille pour une organisation partenaire (ADR 0101) : sa portée découle alors des sites que cette
 * organisation dessert. Sans appartenance, il relève du donneur d'ordre.
 */
public record AppartenanceOrganisation(LocataireId locataire, UtilisateurId utilisateur, OrganisationPartenaireId organisation) {

    public AppartenanceOrganisation {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(utilisateur, "utilisateur");
        Objects.requireNonNull(organisation, "organisation");
    }
}
