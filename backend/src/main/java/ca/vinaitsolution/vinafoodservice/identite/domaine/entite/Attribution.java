package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributionId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PorteeAttribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Objects;

/** Attribution d'un rôle à un utilisateur, pour tout le tenant ou une installation ; créée par {@link Utilisateur#attribuer}. */
public record Attribution(AttributionId id, LocataireId locataire, Cible cible, PorteeAttribution portee) {

    /** L'utilisateur et le rôle attribué, du même tenant. */
    public record Cible(UtilisateurId utilisateur, RoleId role) {

        public Cible {
            Objects.requireNonNull(utilisateur, "utilisateur");
            Objects.requireNonNull(role, "role");
        }
    }

    public Attribution {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(cible, "cible");
        Objects.requireNonNull(portee, "portee");
    }
}
