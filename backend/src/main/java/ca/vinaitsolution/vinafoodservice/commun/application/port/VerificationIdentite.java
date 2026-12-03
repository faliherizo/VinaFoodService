package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;

/**
 * Port partagé (VM-13, ADR 0054), implémenté par le module identite ; placé dans commun comme {@code PersonnesHabilitees} pour qu'un
 * module consommateur ne dépende pas d'identite (cycle audit → intervention → identite → … → audit) : preuve fraîche de l'identité de la personne connectée avant un geste qui
 * l'engage (signature d'une note). Même contrôle que l'enrôlement du second facteur (ADR 0045) : mot de passe ressaisi, vérifié par
 * la méthode de la session (compte local ou annuaire), depuis une plage interne de l'organisme. Types neutres ; le mot de passe n'est
 * jamais conservé ni journalisé, et tout refus est inscrit au journal des accès.
 */
public interface VerificationIdentite {

    /** Issue de la vérification. */
    enum Resultat {
        /** Le mot de passe ressaisi est juste. */
        CONFIRMEE,
        /** Mot de passe refusé, compte introuvable ou en délai d'attente. */
        REFUSEE,
        /** La session ne permet pas cette preuve : méthode sans mot de passe (fournisseur externe) ou demande hors des plages internes. */
        INDISPONIBLE
    }

    /**
     * Preuve présentée : sujet de la personne, méthode de la session ({@code locale}, {@code annuaire}), mot de passe ressaisi et
     * adresse source de la demande. Le mot de passe n'apparaît jamais dans {@code toString()}.
     */
    record Preuve(String sujet, String methode, String motDePasse, Optional<String> origine) {

        public Preuve {
            Objects.requireNonNull(sujet, "sujet");
            Objects.requireNonNull(methode, "methode");
            Objects.requireNonNull(origine, "origine");
        }

        @Override
        public String toString() {
            return "Preuve[methode=" + methode + ", motDePasse=***]";
        }
    }

    Resultat verifier(LocataireId locataire, Preuve preuve);
}
