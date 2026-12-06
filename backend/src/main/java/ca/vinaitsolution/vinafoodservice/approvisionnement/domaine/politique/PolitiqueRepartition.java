package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.politique;

import java.math.BigDecimal;

/**
 * Répartition des convives d'un repas entre ses choix (ADR 0104, 0122) : combien de portions de chaque mets préparer. Stratégie du
 * logiciel, publiée par son code dans les facteurs du calcul ; la popularité (VF-17) en offrira une autre.
 */
public interface PolitiqueRepartition {

    String code();

    /** Portions d'un des {@code choix} mets d'un repas servi à {@code presences} convives ({@code choix} ≥ 1). */
    BigDecimal portions(int presences, int choix);
}
