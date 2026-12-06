package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

/**
 * Périmètre d'un profil de tableau de bord (EF-60, ADR 0141) : un site à la fois (terrain), les sites de la portée de l'utilisateur
 * (gestionnaire, direction), ou le tenant entier consolidé (organisation).
 */
public enum PerimetreTableau {
    SITE,
    PORTEE,
    TENANT
}
