package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;

/**
 * Entrée du journal des accès (10_securite §4, ADR 0045). Jamais de mot de passe, code, défi ni jeton ; le sujet n'est inscrit que
 * s'il désigne un utilisateur du tenant (un identifiant inconnu peut être un mot de passe saisi dans le mauvais champ).
 */
public record EvenementAcces(LocataireId locataire, Nature nature, Optional<SujetUtilisateur> sujet,
                             Optional<MethodeAuthentification> methode, Optional<AdresseReseau> origine, String detail) {

    static final int DETAIL_MAXIMAL = 500;

    /** Ce qui est arrivé. */
    public enum Nature {
        CONNEXION_REUSSIE,
        CONNEXION_REFUSEE,
        SECOND_FACTEUR_EXIGE,
        SECOND_FACTEUR_REUSSI,
        SECOND_FACTEUR_REFUSE,
        SECOND_FACTEUR_ENROLE,
        SECOND_FACTEUR_REINITIALISE,
        ROLES_RETIRES_PAR_ANNUAIRE,
        DECONNEXION,
        REAUTHENTIFICATION_REFUSEE
    }

    public EvenementAcces {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(methode, "methode");
        Objects.requireNonNull(origine, "origine");
        detail = detail == null ? "" : detail.substring(0, Math.min(detail.length(), DETAIL_MAXIMAL));
    }
}
