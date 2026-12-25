package ca.vinaitsolution.vinafoodservice.notification.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/**
 * Types de notification (MT-08 a, règle 1) : stratégies du code, chacune avec la vue de l'application vers laquelle elle mène. Un type
 * désignable est envoyé aux destinataires que le tenant désigne ; les autres sont adressés par l'événement lui-même (ADR 0122).
 */
public enum TypeNotification {
    ALERTE_PORTEUR("/alertes", true),
    MESSAGE_EN_EXCEPTION("/administration/integration", true),
    /** Événement de sécurité détecté (ST-12 a) : signalement immédiat de CT-10.15.04 b. */
    EVENEMENT_SECURITE("/administration/securite", true),
    /** Bon de commande émis (EF-37, ADR 0122) : avis au courriel du canal du fournisseur, qui consulte le bon dans le portail. */
    BON_DE_COMMANDE("/approvisionnement/commandes", false),
    /** Avenant au bon envoyé (EF-37, VF-92) : avis au courriel du canal du fournisseur, qui consulte le bon modifié dans le portail. */
    AVENANT_DE_COMMANDE("/approvisionnement/commandes", false),
    /** Commande émise annulée (EF-37, VF-92) : avis au courriel du canal du fournisseur. */
    COMMANDE_ANNULEE("/approvisionnement/commandes", false),
    /** Demande de remboursement des retours d'une réception (EF-40, ADR 0130) : avis au courriel du canal du fournisseur. */
    DEMANDE_REMBOURSEMENT("/approvisionnement/receptions", false),
    /** Réponse du fournisseur par le portail à une demande de crédit ou de charge (EF-43, ADR 0174) : avis aux destinataires désignés. */
    REPONSE_FOURNISSEUR("/finances/prix-factures", true),
    /**
     * Changement d'état d'une demande de traiteur par une autre personne que le résident (ADR 0171) : avis à l'adresse qu'il a
     * consentie pour cette demande, qui mène à « Mes demandes ».
     */
    DEMANDE_TRAITEUR("/resident/traiteur", false),
    /**
     * Résumé des avis d'alertes nouveaux d'une personne qui l'a consenti (VF-59, ADR 0186) : à l'adresse nominative de son compte,
     * dans sa langue, sans alerte, site ni nombre ; mène à « Mes avis ».
     */
    AVIS_ALERTES("/alertes#mes-avis", false);

    private final String chemin;
    private final boolean estDesignable;

    TypeNotification(String chemin, boolean estDesignable) {
        this.chemin = chemin;
        this.estDesignable = estDesignable;
    }

    public String chemin() {
        return chemin;
    }

    public boolean estDesignable() {
        return estDesignable;
    }

    /** Type dont le tenant désigne les destinataires ; vide pour un nom inconnu ou un type adressé par son événement. */
    public static Optional<TypeNotification> designable(String nom) {
        return Arrays.stream(values()).filter(TypeNotification::estDesignable).filter(type -> type.name().equals(nom)).findFirst();
    }
}
