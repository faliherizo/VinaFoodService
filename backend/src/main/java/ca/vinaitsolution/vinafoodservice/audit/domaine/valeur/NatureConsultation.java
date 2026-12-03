package ca.vinaitsolution.vinafoodservice.audit.domaine.valeur;

/** Natures de consultation sensible consignées (MCD §5) ; invariant de la preuve, pas une liste métier configurable. */
public enum NatureConsultation {
    DEMASQUAGE_IDENTIFIANT,
    /** Patient présent dans un export nominatif (ST-08, CA-3) ; l'élément est l'export. */
    EXPORT_NOMINATIF,
    /** Données du patient remises à une destination externe (ST-07 c, A-15) ; l'élément est la transmission. */
    TRANSMISSION_EXTERNE,
    /** Ligne du temps de l'usager ouverte (VM-08, EF-34, matrice des opérations) ; l'élément est l'usager. */
    LIGNE_TEMPS,
    /** Intervention consignée (VM-12, EF-34) ; l'élément est l'intervention. */
    INTERVENTION_CONSIGNEE,
    /** Suivi daté ajouté à une intervention (VM-12) ; l'élément est l'intervention. */
    INTERVENTION_SUIVIE,
    /** Correction motivée d'une intervention (VM-12) ; l'élément est l'intervention. */
    INTERVENTION_CORRIGEE,
    /** Note évolutive générée d'un modèle (VM-13, EF-15) ; l'élément est la note. */
    NOTE_GENEREE,
    /** Version ajoutée au texte d'une note (VM-13) ; l'élément est la note. */
    NOTE_MODIFIEE,
    /** Version d'une note signée après ré-authentification (VM-13, EF-15) ; l'élément est la note. */
    NOTE_SIGNEE,
    /** PDF d'une note produit : NAM et dossier divulgués (VM-13, EF-16) ; l'élément est la note. */
    NOTE_IMPRIMEE,
    /** PDF d'une note remis au dossier de l'usager, par HL7 ou récupération (VM-13c, ADR 0060) ; l'élément est la note. */
    NOTE_DEPOSEE
}
