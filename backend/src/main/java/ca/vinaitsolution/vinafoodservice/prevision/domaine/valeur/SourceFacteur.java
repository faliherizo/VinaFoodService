package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

/**
 * Source d'un facteur publié par une recommandation (ADR 0104) : d'où vient le chiffre qu'il apporte ; {@code EXCLUSIONS} : présences
 * réelles de la fenêtre écartées parce qu'exclues des calculs (VF-39), sans effet propre.
 */
public enum SourceFacteur {
    CEDULES,
    HISTORIQUE,
    TRAVAUX,
    EVENEMENT,
    EXCLUSIONS
}
