package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

/**
 * Verdict du contrôle d'une ligne de facture (EF-43 ; maquette 17) : conforme, écart toléré (« sous le seuil »), écart qui appelle une
 * demande de crédit ou de charge, contrôle suspendu faute de réception attestée, ou aucun prix de référence à la date de livraison.
 */
public enum StatutLigneControlee {
    CONFORME,
    SOUS_LE_SEUIL,
    EN_ECART,
    SUSPENDU,
    SANS_PRIX
}
