package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

/** État d'une alerte pour le tenant : nouvelle (aucun accusé), vue, ou traitée (accusé motivé, la retire des alertes actives). */
public enum EtatAlerte {
    NOUVELLE,
    VUE,
    TRAITEE;

    public boolean estActive() {
        return this != TRAITEE;
    }
}
