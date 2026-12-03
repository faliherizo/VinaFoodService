package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Trace, dans la plateforme, d'une personne qui se connecte par l'annuaire (ADR 0045) : génération des sessions (déconnexion), échecs
 * et délai progressif — le même que celui du compte local ({@link CompteLocal#delai}) : il retient aussi un tiers de faire verrouiller
 * le compte Active Directory de la personne. Aucun mot de passe : l'annuaire en est seul juge.
 */
public final class CompteAnnuaire {

    /** Échecs tolérés avant le premier délai, et délai maximal : ceux du compte local par défaut (VM-02). */
    static final int ECHECS_TOLERES = 5;
    static final Duration DELAI_MAXIMAL = Duration.ofMinutes(15);

    private final LocataireId locataire;
    private final UtilisateurId utilisateur;
    private Etat etat;

    /** Génération des sessions, échecs consécutifs, fin du délai d'attente, dernière connexion réussie. */
    public record Etat(int generation, int echecs, Optional<Instant> essaiPermisLe, Optional<Instant> derniereConnexionLe) {

        public Etat {
            Objects.requireNonNull(essaiPermisLe, "essaiPermisLe");
            Objects.requireNonNull(derniereConnexionLe, "derniereConnexionLe");
            if (generation < 0 || echecs < 0) {
                throw new IllegalArgumentException("Compteurs négatifs");
            }
        }

        static Etat initial() {
            return new Etat(0, 0, Optional.empty(), Optional.empty());
        }
    }

    public CompteAnnuaire(LocataireId locataire, UtilisateurId utilisateur, Etat etat) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.utilisateur = Objects.requireNonNull(utilisateur, "utilisateur");
        this.etat = Objects.requireNonNull(etat, "etat");
    }

    /** Compte de la première connexion par l'annuaire d'un utilisateur inscrit. */
    public static CompteAnnuaire ouvrir(Utilisateur utilisateur) {
        return new CompteAnnuaire(utilisateur.locataire(), utilisateur.id(), Etat.initial());
    }

    public boolean estEnAttente(Instant maintenant) {
        return etat.essaiPermisLe().filter(maintenant::isBefore).isPresent();
    }

    /** Mot de passe refusé par l'annuaire : au-delà des échecs tolérés, délai qui double, borné. */
    public void enregistrerEchec(Instant maintenant) {
        int echecs = etat.echecs() + 1;
        Optional<Instant> essaiPermisLe = echecs < ECHECS_TOLERES ? Optional.empty()
                : Optional.of(maintenant.plus(CompteLocal.delai(echecs - ECHECS_TOLERES, DELAI_MAXIMAL)));
        etat = new Etat(etat.generation(), echecs, essaiPermisLe, etat.derniereConnexionLe());
    }

    public void enregistrerSucces(Instant maintenant) {
        etat = new Etat(etat.generation(), 0, Optional.empty(), Optional.of(maintenant));
    }

    /** Ferme toutes les sessions ouvertes par l'annuaire (déconnexion). */
    public void revoquerSessions() {
        etat = new Etat(etat.generation() + 1, etat.echecs(), etat.essaiPermisLe(), etat.derniereConnexionLe());
    }

    public LocataireId locataire() {
        return locataire;
    }

    public UtilisateurId utilisateur() {
        return utilisateur;
    }

    public Etat etat() {
        return etat;
    }
}
