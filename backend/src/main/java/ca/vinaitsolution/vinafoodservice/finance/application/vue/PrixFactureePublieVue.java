package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Ligne de facture rapprochée du prix convenu (VF-60) : la facture (identifiant, numéro, date, fournisseur, commande, jour de
 * livraison), la denrée (identifiant, désignation facturée), la quantité facturée et les prix par unité de commande — facturé et
 * convenu, avec la tolérance négociée et le numéro du contrat qui le fixe.
 */
public record PrixFactureePublieVue(Facture facture, UUID denreeId, String designation, BigDecimal quantite, Prix prix) {

    /** Facture et commande rattachée. */
    public record Facture(UUID id, String numero, LocalDate date, String fournisseurNom, String commandeNumero, LocalDate livreeLe) {

        public Facture {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(date, "date");
            Objects.requireNonNull(fournisseurNom, "fournisseurNom");
            Objects.requireNonNull(commandeNumero, "commandeNumero");
            Objects.requireNonNull(livreeLe, "livreeLe");
        }
    }

    /** Prix facturé, prix convenu, tolérance négociée (en %) et contrat. */
    public record Prix(BigDecimal facture, BigDecimal convenu, BigDecimal toleranceAccord, String accord) {

        public Prix {
            Objects.requireNonNull(facture, "facture");
            Objects.requireNonNull(convenu, "convenu");
            Objects.requireNonNull(toleranceAccord, "toleranceAccord");
            Objects.requireNonNull(accord, "accord");
        }
    }

    public PrixFactureePublieVue {
        Objects.requireNonNull(facture, "facture");
        Objects.requireNonNull(denreeId, "denreeId");
        Objects.requireNonNull(designation, "designation");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(prix, "prix");
    }
}
