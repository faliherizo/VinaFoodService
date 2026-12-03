package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Défi du second facteur (ADR 0045) : remis après un mot de passe juste, il ne vaut qu'une vérification du code — ni session ni
 * accès. Conservé par son empreinte ; {@value #ESSAIS_MAXIMUM} codes au plus, {@link #VALIDITE} ; la génération du compte au moment
 * du mot de passe est reprise par la session (une déconnexion intercalée le périme).
 */
public record DefiSecondFacteur(LocataireId locataire, String empreinte, Porteur porteur, Instant expireLe, int essais) {

    public static final Duration VALIDITE = Duration.ofMinutes(5);
    public static final int ESSAIS_MAXIMUM = 5;

    /** La personne, la méthode du mot de passe vérifié et la génération de son compte. */
    public record Porteur(UtilisateurId utilisateur, MethodeAuthentification methode, int generation) {

        public Porteur {
            Objects.requireNonNull(utilisateur, "utilisateur");
            Objects.requireNonNull(methode, "methode");
        }
    }

    public DefiSecondFacteur {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(empreinte, "empreinte");
        Objects.requireNonNull(porteur, "porteur");
        Objects.requireNonNull(expireLe, "expireLe");
        if (essais < 0 || essais > ESSAIS_MAXIMUM) {
            throw new IllegalArgumentException("Essais hors bornes");
        }
    }

    public static DefiSecondFacteur emettre(LocataireId locataire, String empreinte, Porteur porteur, Instant maintenant) {
        return new DefiSecondFacteur(locataire, empreinte, porteur, maintenant.plus(VALIDITE), 0);
    }

    /** Encore utilisable : non expiré et essais restants. */
    public boolean estValable(Instant maintenant) {
        return maintenant.isBefore(expireLe) && essais < ESSAIS_MAXIMUM;
    }

    /** Un code faux de plus. */
    public DefiSecondFacteur apresUnEssai() {
        return new DefiSecondFacteur(locataire, empreinte, porteur, expireLe, essais + 1);
    }
}
