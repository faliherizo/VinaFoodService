package ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Gravité des alertes (EF-47, ADR 0149) : invariants du domaine, communs à tous les tenants ; seuls les seuils sont des données du
 * tenant. Une échéance passée est critique, une échéance du jour ou du lendemain appelle un avertissement, une plus lointaine
 * informe. Un écart ou une part de pertes d'au moins deux fois le seuil est critique. Un stock au niveau critique ou en dessous
 * est critique ; dans la marge au-dessus, il appelle un avertissement.
 */
public final class PolitiqueGraviteAlertes {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    private PolitiqueGraviteAlertes() {
    }

    public static GraviteAlerte selonEcheance(LocalDate echeance, LocalDate aujourdhui) {
        if (echeance.isBefore(aujourdhui)) {
            return GraviteAlerte.CRITIQUE;
        }
        return echeance.isAfter(aujourdhui.plusDays(1)) ? GraviteAlerte.INFORMATION : GraviteAlerte.AVERTISSEMENT;
    }

    /** Écart en valeur absolue, comparé au seuil en pourcentage ; vide sous le seuil. */
    public static Optional<GraviteAlerte> selonEcart(BigDecimal pourcentage, int seuil) {
        BigDecimal absolu = pourcentage.abs();
        if (absolu.compareTo(BigDecimal.valueOf(seuil)) < 0) {
            return Optional.empty();
        }
        return Optional.of(absolu.compareTo(BigDecimal.valueOf(2L * seuil)) >= 0 ? GraviteAlerte.CRITIQUE
                : GraviteAlerte.AVERTISSEMENT);
    }

    /** Stock comparé au niveau critique et à sa marge en pourcentage ; vide au-dessus de la marge. */
    public static Optional<GraviteAlerte> selonNiveau(BigDecimal stock, BigDecimal niveau, int margePourcentage) {
        if (stock.compareTo(niveau) <= 0) {
            return Optional.of(GraviteAlerte.CRITIQUE);
        }
        BigDecimal plafond = niveau.add(niveau.multiply(BigDecimal.valueOf(margePourcentage)).divide(CENT));
        return stock.compareTo(plafond) <= 0 ? Optional.of(GraviteAlerte.AVERTISSEMENT) : Optional.empty();
    }
}
