package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

/**
 * Nature de la donnée qu'une anomalie vise, la nature de la saisie tracée qui la produit (EF-62) et l'écran où l'on corrige :
 * présence réelle d'un repas, production d'un repas (portions produites et servies), compte d'inventaire ; et les analyses qu'une
 * anomalie sur elle peut fausser.
 */
public enum NatureObjetAnomalie {
    PRESENCE("prevision.presence-reelle", EcranAnomalie.PRESENCES,
            Set.of(AnalyseFaussee.PREVISION_PRESENCES, AnalyseFaussee.BESOINS_COMMANDES, AnalyseFaussee.QUANTITES_RECOMMANDEES)),
    PRODUCTION("production.repas", EcranAnomalie.PRODUCTION,
            Set.of(AnalyseFaussee.POPULARITE, AnalyseFaussee.QUANTITES_RECOMMANDEES, AnalyseFaussee.RAPPORTS_COUTS)),
    COMPTE("inventaire.compte", EcranAnomalie.INVENTAIRE, Set.of(AnalyseFaussee.ECARTS_INVENTAIRE));

    private final String saisie;
    private final EcranAnomalie ecran;
    private final Set<AnalyseFaussee> faussees;

    NatureObjetAnomalie(String saisie, EcranAnomalie ecran, Set<AnalyseFaussee> faussees) {
        this.saisie = saisie;
        this.ecran = ecran;
        this.faussees = faussees;
    }

    public EcranAnomalie ecran() {
        return ecran;
    }

    /** Analyses et recommandations qui lisent cette donnée : celles qu'une anomalie sur elle peut fausser. */
    public Set<AnalyseFaussee> faussees() {
        return faussees;
    }

    /** Nature de l'objet d'une saisie tracée ; vide pour une saisie que la détection ne connaît pas. */
    public static Optional<NatureObjetAnomalie> deLaSaisie(String nature) {
        return Arrays.stream(values()).filter(objet -> objet.saisie.equals(nature)).findFirst();
    }
}
