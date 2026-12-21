package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Réglage d'un type d'anomalie par le tenant (EF-63) : activé ou non, son seuil et sa fenêtre, dans les bornes du type. */
public record ReglageAnomalie(TypeAnomalie type, boolean estActif, int seuil, int fenetre) {

    public static final String SEUIL_INVALIDE = "pilotage.anomalies.seuil-invalide";
    public static final String FENETRE_INVALIDE = "pilotage.anomalies.fenetre-invalide";
    /** Second réglage en montant (VF-60, prix facturé) : l'erreur nomme ce qu'il faut corriger, un montant et non une fenêtre. */
    public static final String MONTANT_INVALIDE = "pilotage.anomalies.montant-invalide";

    /** @throws ValidationEchouee si le seuil ou la fenêtre sort des bornes du type (les deux erreurs ensemble) */
    public ReglageAnomalie {
        Objects.requireNonNull(type, "type");
        List<ErreurChamp> erreurs = new ArrayList<>();
        if (!type.seuil().admet(seuil)) {
            erreurs.add(new ErreurChamp("seuil", SEUIL_INVALIDE));
        }
        if (!type.fenetre().admet(fenetre)) {
            erreurs.add(new ErreurChamp("fenetre", type.fenetre().unite() == UniteSeuil.MONTANT ? MONTANT_INVALIDE : FENETRE_INVALIDE));
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
    }
}
