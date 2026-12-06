package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.politique;

import java.math.BigDecimal;
import java.math.MathContext;

/** Parts égales (même règle que le coût prévisionnel, ADR 0121) : chaque choix d'un repas reçoit présences ÷ nombre de choix portions. */
public class PolitiqueRepartitionPartsEgales implements PolitiqueRepartition {

    public static final String CODE = "parts-egales";

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public BigDecimal portions(int presences, int choix) {
        if (choix < 1) {
            throw new IllegalArgumentException("Un repas réparti offre au moins un choix");
        }
        return BigDecimal.valueOf(presences).divide(BigDecimal.valueOf(choix), MathContext.DECIMAL128);
    }
}
