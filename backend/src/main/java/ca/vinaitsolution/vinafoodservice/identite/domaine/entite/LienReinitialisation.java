package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Lien de réinitialisation d'un compte local (DV-4.7, EF-32) : à usage unique, expirant, conservé par l'empreinte de son jeton ;
 * un seul en cours par compte. Un nouveau lien n'est émis qu'une minute au moins après le précédent (pas de rafale de courriels).
 */
public record LienReinitialisation(LocataireId locataire, UtilisateurId utilisateur, String empreinte, Instant emisLe, Instant expireLe) {

    static final Duration INTERVALLE_MINIMAL = Duration.ofMinutes(1);

    public LienReinitialisation {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(utilisateur, "utilisateur");
        Objects.requireNonNull(empreinte, "empreinte");
        Objects.requireNonNull(emisLe, "emisLe");
        Objects.requireNonNull(expireLe, "expireLe");
    }

    public static LienReinitialisation emettre(CompteLocal compte, String empreinte, Instant maintenant, Duration validite) {
        return new LienReinitialisation(compte.locataire(), compte.utilisateur(), empreinte, maintenant, maintenant.plus(validite));
    }

    public boolean estExpire(Instant maintenant) {
        return !maintenant.isBefore(expireLe);
    }

    /** Émis il y a moins d'une minute : une nouvelle demande est ignorée en silence. */
    public boolean estRecent(Instant maintenant) {
        return maintenant.isBefore(emisLe.plus(INTERVALLE_MINIMAL));
    }
}
