package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

/**
 * Classe de sensibilité d'un identifiant (MCD §6). Invariant technique du logiciel, pas une liste métier : elle décide du
 * masquage par défaut et de la justification exigée pour activer le type (principe de nécessité, Contrat 10.15.03 a).
 */
public enum Sensibilite {
    FAIBLE,
    MODEREE,
    ELEVEE;

    public boolean exigeJustificationActivation() {
        return this == ELEVEE;
    }
}
