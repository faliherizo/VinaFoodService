package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Cumuls des écritures d'un site sur une période (EF-51) : engagé, réalisé, solde à payer et débours, au cent. Le solde à payer est
 * celui de la période : les comptes à payer et les ajustements, moins les débours.
 */
public record Cumuls(BigDecimal engage, BigDecimal realise, BigDecimal aPayer, BigDecimal debours) {

    public static final Cumuls AUCUN = new Cumuls(BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2),
            BigDecimal.ZERO.setScale(2));

    public Cumuls {
        Objects.requireNonNull(engage, "engage");
        Objects.requireNonNull(realise, "realise");
        Objects.requireNonNull(aPayer, "aPayer");
        Objects.requireNonNull(debours, "debours");
    }

    /** Cumuls augmentés d'une écriture de cette nature et de ce montant signé. */
    public Cumuls plus(NatureEcriture nature, BigDecimal montant) {
        return new Cumuls(nature.estEngagement() ? engage.add(montant) : engage, nature.estRealise() ? realise.add(montant) : realise,
                aPayer.add(montant.multiply(BigDecimal.valueOf(nature.sensAPayer()))),
                nature == NatureEcriture.DEBOURS ? debours.add(montant) : debours);
    }

    public Cumuls plus(Cumuls autres) {
        return new Cumuls(engage.add(autres.engage), realise.add(autres.realise), aPayer.add(autres.aPayer), debours.add(autres.debours));
    }
}
