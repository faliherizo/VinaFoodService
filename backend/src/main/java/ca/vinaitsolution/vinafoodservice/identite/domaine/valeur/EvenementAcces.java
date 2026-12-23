package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.ActiviteAccesConsignee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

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
        REAUTHENTIFICATION_REFUSEE,
        /** Fichier de données remis à la personne (ADR 0196) ; le détail porte le code de l'export. */
        EXPORT_DONNEES
    }

    /** Natures comptées par genre d'activité surveillée (ADR 0196) : refus d'authentification, exports. */
    private static final Map<ActiviteAccesConsignee.Genre, Set<Nature>> SURVEILLEES = Map.of(
            ActiviteAccesConsignee.Genre.ECHEC_AUTHENTIFICATION,
            Set.of(Nature.CONNEXION_REFUSEE, Nature.SECOND_FACTEUR_REFUSE, Nature.REAUTHENTIFICATION_REFUSEE),
            ActiviteAccesConsignee.Genre.EXPORT, Set.of(Nature.EXPORT_DONNEES));

    public EvenementAcces {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(methode, "methode");
        Objects.requireNonNull(origine, "origine");
        detail = detail == null ? "" : detail.substring(0, Math.min(detail.length(), DETAIL_MAXIMAL));
    }

    /**
     * Activité surveillée par la détection d'accès anormaux (ADR 0196) : un refus d'authentification qui nomme un compte du tenant, ou
     * un export ; rien pour un refus sans sujet (identifiant inconnu, peut-être un mot de passe) ni pour une autre nature.
     */
    public Optional<ActiviteAccesConsignee> activiteSurveillee() {
        return Arrays.stream(ActiviteAccesConsignee.Genre.values()).filter(genre -> natures(genre).contains(nature)).findFirst()
                .flatMap(genre -> sujet.map(personne -> new ActiviteAccesConsignee(locataire, personne.valeur(), genre)));
    }

    /** Natures que compte la détection pour ce genre d'activité. */
    public static Set<Nature> natures(ActiviteAccesConsignee.Genre genre) {
        return SURVEILLEES.get(genre);
    }
}
