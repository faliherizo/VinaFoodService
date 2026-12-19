package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

/** Nature de l'objet d'une alerte, et l'écran où l'on agit sur lui. */
public enum NatureObjetAlerte {
    LOT(EcranAlerte.LOTS),
    CONGELATION(EcranAlerte.REGISTRE_CONGELATION),
    SURPLUS(EcranAlerte.REGISTRE_SURPLUS),
    DENREE(EcranAlerte.INVENTAIRE),
    PERTES(EcranAlerte.RAPPORTS_PERTES),
    ANOMALIE(EcranAlerte.ANOMALIES),
    BUDGET(EcranAlerte.BUDGETS);

    private final EcranAlerte ecran;

    NatureObjetAlerte(EcranAlerte ecran) {
        this.ecran = ecran;
    }

    public EcranAlerte ecran() {
        return ecran;
    }
}
