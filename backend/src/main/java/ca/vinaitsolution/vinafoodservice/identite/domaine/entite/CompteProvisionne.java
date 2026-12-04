package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomUtilisateurScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Objects;

/**
 * Compte créé par le provisionnement SCIM (ENF-08, ADR 0111) : l'utilisateur, son nom d'utilisateur SCIM et son identifiant externe.
 * Le nom d'utilisateur peut changer chez le client ; le sujet du compte, fixé à la création, ne change pas.
 */
public record CompteProvisionne(UtilisateurId utilisateur, LocataireId locataire, NomUtilisateurScim nomUtilisateur,
                                IdentifiantExterneScim identifiantExterne) {

    public CompteProvisionne {
        Objects.requireNonNull(utilisateur, "utilisateur");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(nomUtilisateur, "nomUtilisateur");
        Objects.requireNonNull(identifiantExterne, "identifiantExterne");
    }

    public CompteProvisionne renomme(NomUtilisateurScim nouveau) {
        return new CompteProvisionne(utilisateur, locataire, nouveau, identifiantExterne);
    }
}
