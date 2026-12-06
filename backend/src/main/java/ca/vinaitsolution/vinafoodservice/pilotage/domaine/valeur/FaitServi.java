package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Portions servies d'un mets à un repas d'un site pendant les périodes A et B, et ses coûts par portion (ADR 0128). La variation
 * se décompose en trois parts, dans cet ordre (méthode séquentielle) : recettes servies au coût de A, puis composition (version de B
 * aux prix de A), puis prix (version de B aux prix de B). Les parts somment exactement l'écart.
 */
public record FaitServi(BigDecimal portionsA, BigDecimal portionsB, CoutsUnitaires couts) {

    public FaitServi {
        Objects.requireNonNull(portionsA, "portionsA");
        Objects.requireNonNull(portionsB, "portionsB");
        Objects.requireNonNull(couts, "couts");
        if (portionsA.signum() < 0 || portionsB.signum() < 0) {
            throw new IllegalArgumentException("Des portions servies ne sont jamais négatives");
        }
    }

    public Contribution contribution() {
        BigDecimal aa = montant(couts.periodeA());
        BigDecimal ba = montant(couts.versionBAuxPrixA());
        BigDecimal bb = montant(couts.periodeB());
        Attribution attribution = new Attribution(portionsB.multiply(bb.subtract(ba)), portionsB.multiply(ba.subtract(aa)),
                portionsB.subtract(portionsA).multiply(aa));
        return new Contribution(new Contribution.Montants(portionsA.multiply(aa), portionsB.multiply(bb)),
                new Contribution.Montants(portionsA, portionsB), attribution, lacunes());
    }

    private Contribution.Lacunes lacunes() {
        boolean servieA = portionsA.signum() > 0;
        boolean servieB = portionsB.signum() > 0;
        boolean manqueA = servieA && couts.periodeA().isEmpty();
        boolean manqueB = servieB && couts.periodeB().isEmpty();
        return new Contribution.Lacunes(servieA && partiel(couts.periodeA()), servieB && partiel(couts.periodeB()),
                manqueA || manqueB ? 1 : 0, 0);
    }

    private static boolean partiel(Optional<CoutUnitaire> cout) {
        return cout.map(CoutUnitaire::estPartiel).orElse(true);
    }

    private static BigDecimal montant(Optional<CoutUnitaire> cout) {
        return cout.map(CoutUnitaire::montant).orElse(BigDecimal.ZERO);
    }
}
