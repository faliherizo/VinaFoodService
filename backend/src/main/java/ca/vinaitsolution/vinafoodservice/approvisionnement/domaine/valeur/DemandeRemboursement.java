package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** Demande de remboursement au fournisseur, créée à l'attestation (EF-40) : ses retours et leur montant total. */
public record DemandeRemboursement(NumeroDemandeRemboursement numero, List<RetourFournisseur> retours) {

    public DemandeRemboursement {
        Objects.requireNonNull(numero, "numero");
        retours = List.copyOf(retours);
        if (retours.isEmpty()) {
            throw new IllegalArgumentException("Demande de remboursement sans retour");
        }
    }

    public BigDecimal montant() {
        return retours.stream().map(RetourFournisseur::montant).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
