package ca.vinaitsolution.vinafoodservice.incident.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.ActiviteAccesConsignee;

/** Nature d'un événement de sécurité : stratégies de détection du code (ST-12 a, ADR 0196). */
public enum NatureEvenement {
    /** Démasquages répétés (ST-12 a de VinaMedic) : plus rien ne la produit ; lue pour les événements déjà consignés (ADR 0196). */
    ACCES_ANORMAL,
    /** Échecs d'authentification d'un même compte au-delà du seuil du tenant. */
    ECHECS_AUTHENTIFICATION_REPETES,
    /** Exports de données d'une même personne au-delà du seuil du tenant. */
    EXPORTS_MASSIFS;

    /** Nature de l'événement qu'ouvre la détection d'un genre d'activité. */
    public static NatureEvenement pour(ActiviteAccesConsignee.Genre genre) {
        return switch (genre) {
            case ECHEC_AUTHENTIFICATION -> ECHECS_AUTHENTIFICATION_REPETES;
            case EXPORT -> EXPORTS_MASSIFS;
        };
    }
}
