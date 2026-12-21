package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

/**
 * Nature de la donnée qu'une anomalie vise, la nature de la saisie tracée qui la produit (EF-62) et l'écran où l'on corrige :
 * présence réelle d'un repas, production d'un repas (portions produites et servies), compte d'inventaire, perte d'une denrée au
 * stock, article reçu d'une commande (VF-39), ligne d'une facture fournisseur (VF-60) ; et les analyses qu'une anomalie sur elle peut fausser. Pertes et réceptions ne sont pas
 * tracées au journal des saisies, ni les factures : leur nature n'y figure pas.
 */
public enum NatureObjetAnomalie {
    PRESENCE("prevision.presence-reelle", EcranAnomalie.PRESENCES,
            Set.of(AnalyseFaussee.PREVISION_PRESENCES, AnalyseFaussee.BESOINS_COMMANDES, AnalyseFaussee.QUANTITES_RECOMMANDEES)),
    PRODUCTION("production.repas", EcranAnomalie.PRODUCTION,
            Set.of(AnalyseFaussee.POPULARITE, AnalyseFaussee.QUANTITES_RECOMMANDEES, AnalyseFaussee.RAPPORTS_COUTS)),
    COMPTE("inventaire.compte", EcranAnomalie.INVENTAIRE, Set.of(AnalyseFaussee.ECARTS_INVENTAIRE)),
    PERTE(EcranAnomalie.PERTES, Set.of(AnalyseFaussee.ECARTS_INVENTAIRE, AnalyseFaussee.RAPPORTS_COUTS)),
    RECEPTION(EcranAnomalie.RECEPTIONS, Set.of(AnalyseFaussee.ECARTS_INVENTAIRE, AnalyseFaussee.BESOINS_COMMANDES,
            AnalyseFaussee.RAPPORTS_COUTS)),
    FACTURE(EcranAnomalie.PRIX_FACTURES, Set.of(AnalyseFaussee.RAPPORTS_COUTS));

    private final Optional<String> saisie;
    private final EcranAnomalie ecran;
    private final Set<AnalyseFaussee> faussees;

    NatureObjetAnomalie(String saisie, EcranAnomalie ecran, Set<AnalyseFaussee> faussees) {
        this.saisie = Optional.of(saisie);
        this.ecran = ecran;
        this.faussees = faussees;
    }

    /** Donnée lue par un port publié, sans saisie au journal : aucune trace ne la produit. */
    NatureObjetAnomalie(EcranAnomalie ecran, Set<AnalyseFaussee> faussees) {
        this.saisie = Optional.empty();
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
        return Arrays.stream(values()).filter(objet -> objet.saisie.filter(saisie -> saisie.equals(nature)).isPresent()).findFirst();
    }
}
