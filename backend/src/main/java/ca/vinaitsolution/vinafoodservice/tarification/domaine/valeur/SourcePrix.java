package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

/** Provenance d'une liste de prix : un fichier chargé (VF-03) ou l'API d'un fournisseur (VF-28), soumis au même contrôle. */
public enum SourcePrix {
    FICHIER,
    API
}
