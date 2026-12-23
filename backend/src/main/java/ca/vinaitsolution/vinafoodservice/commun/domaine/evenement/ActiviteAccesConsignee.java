package ca.vinaitsolution.vinafoodservice.commun.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/**
 * Une activité surveillée vient d'être consignée au journal des accès (ADR 0196) : échec d'authentification d'un compte du tenant,
 * ou export de données par une personne. Publiée par {@code identite} dans la transaction de l'entrée ; déclarée dans {@code commun}
 * comme son port de comptage {@code ActiviteAcces}, car {@code incident}, qui l'écoute, ne peut dépendre d'{@code identite} sans
 * fermer un cycle. Sujet technique seulement.
 */
public record ActiviteAccesConsignee(LocataireId locataire, String sujet, Genre genre) implements EvenementDomaine {

    /** Genre d'activité surveillée : chacun a sa règle de détection. */
    public enum Genre {
        /** Connexion, second facteur ou réauthentification refusés pour un compte du tenant. */
        ECHEC_AUTHENTIFICATION,
        /** Fichier de données remis à une personne. */
        EXPORT
    }

    public ActiviteAccesConsignee {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(genre, "genre");
    }
}
