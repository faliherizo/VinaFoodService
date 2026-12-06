package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Réception de la commande que la facture règle, telle que le contrôle la lit : attestée ou non, jour de la livraison et quantité
 * gardée (livrée moins retournée) de chaque denrée, en unités de commande. Une denrée absente d'une réception attestée n'a rien reçu.
 */
public record ReceptionConstatee(boolean estAttestee, Optional<LocalDate> livreeLe, Map<DenreeId, BigDecimal> recues) {

    public static final ReceptionConstatee NON_ATTESTEE = new ReceptionConstatee(false, Optional.empty(), Map.of());

    public ReceptionConstatee {
        Objects.requireNonNull(livreeLe, "livreeLe");
        recues = Map.copyOf(recues);
    }

    public BigDecimal recue(DenreeId denree) {
        return recues.getOrDefault(denree, BigDecimal.ZERO);
    }
}
