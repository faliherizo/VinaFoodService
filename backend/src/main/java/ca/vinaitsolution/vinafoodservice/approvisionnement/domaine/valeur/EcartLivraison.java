package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.math.BigDecimal;

/** Exactitude du bon de livraison contre la commande, article par article (EF-41) : quantité livrée égale, inférieure ou supérieure. */
public enum EcartLivraison {
    EXACT,
    MANQUANT,
    EN_TROP;

    public static EcartLivraison entre(BigDecimal commandee, BigDecimal livree) {
        int comparaison = livree.compareTo(commandee);
        if (comparaison == 0) {
            return EXACT;
        }
        return comparaison < 0 ? MANQUANT : EN_TROP;
    }
}
