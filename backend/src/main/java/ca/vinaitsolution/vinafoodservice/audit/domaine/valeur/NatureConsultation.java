package ca.vinaitsolution.vinafoodservice.audit.domaine.valeur;

/**
 * Natures de consultation sensible consignées (MCD §5) ; invariant de la preuve, pas une liste métier configurable. Les natures des
 * modules de santé hérités du socle (ligne du temps, interventions, notes) sont retirées (VF-54) : aucun module ne les produisait.
 */
public enum NatureConsultation {
    DEMASQUAGE_IDENTIFIANT,
    /** Personne présente dans un export nominatif (ST-08, CA-3) ; l'élément est l'export. */
    EXPORT_NOMINATIF,
    /** Données de la personne remises à une destination externe (ST-07 c, A-15) ; l'élément est la transmission. */
    TRANSMISSION_EXTERNE
}
