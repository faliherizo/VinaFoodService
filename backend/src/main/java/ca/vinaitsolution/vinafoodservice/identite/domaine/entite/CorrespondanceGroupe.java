package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CorrespondanceGroupeId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;

import java.util.Objects;

/** Un groupe de l'annuaire donne un rôle de l'organisme (DV-4.4, EF-31) : retirer la personne du groupe lui retire le rôle. */
public record CorrespondanceGroupe(CorrespondanceGroupeId id, LocataireId locataire, NomDistinctif groupe, RoleId role) {

    public CorrespondanceGroupe {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(groupe, "groupe");
        Objects.requireNonNull(role, "role");
    }
}
