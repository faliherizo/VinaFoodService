package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

/**
 * Verdict d'une ligne de lot : à appliquer (validée, pas encore écrite), déjà présente (sa clé naturelle existe : rien ne s'écrit),
 * appliquée (écrite par le module cible) ou rejetée (ses erreurs disent quoi corriger).
 */
public enum StatutLigneReprise {
    A_APPLIQUER,
    INCHANGEE,
    APPLIQUEE,
    REJETEE
}
