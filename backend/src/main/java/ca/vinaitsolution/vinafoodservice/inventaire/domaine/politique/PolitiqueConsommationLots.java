package ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SoldeLot;

import java.math.BigDecimal;
import java.util.List;

/** Ordre dans lequel une sortie du journal consomme les lots d'une denrée (ADR 0132) ; le choix est une donnée de configuration. */
public interface PolitiqueConsommationLots {

    /**
     * Imputations négatives qui retirent au plus {@code quantite} (positive) des lots, sans rendre un lot négatif ; ce que les lots ne
     * couvrent pas sort du stock hors lot.
     */
    List<ImputationLot> consommer(BigDecimal quantite, List<SoldeLot> lots, MouvementId mouvement);
}
