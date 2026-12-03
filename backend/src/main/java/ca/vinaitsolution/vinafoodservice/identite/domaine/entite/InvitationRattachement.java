package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** Invitation d'un compte à rattacher une identité externe : usage unique, durée limitée, empreinte seule conservée (ADR 0036). */
public record InvitationRattachement(LocataireId locataire, UtilisateurId utilisateur, String empreinte, Instant expireLe) {

    private static final Duration DUREE = Duration.ofHours(72);

    public InvitationRattachement {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(utilisateur, "utilisateur");
        Objects.requireNonNull(empreinte, "empreinte");
        Objects.requireNonNull(expireLe, "expireLe");
    }

    /** Invitation du compte, conservée par l'empreinte de son code. */
    public static InvitationRattachement emettre(Utilisateur utilisateur, String empreinte, Instant maintenant) {
        return new InvitationRattachement(utilisateur.locataire(), utilisateur.id(), empreinte, maintenant.plus(DUREE));
    }

    public boolean estExpiree(Instant maintenant) {
        return !maintenant.isBefore(expireLe);
    }
}
