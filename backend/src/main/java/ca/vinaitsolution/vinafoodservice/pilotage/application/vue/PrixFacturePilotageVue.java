package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Ligne de facture rapprochée du prix convenu (EF-63, VF-60) : facture (identifiant, numéro, date, fournisseur, commande, jour de
 * livraison), denrée (identifiant, désignation), quantité facturée, prix facturé et prix convenu par unité de commande, tolérance
 * négociée et contrat qui le fixe.
 */
public record PrixFacturePilotageVue(Facture facture, UUID denreeId, String designation, BigDecimal quantite, Prix prix) {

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

    public PrixFacturePilotageVue {
        Objects.requireNonNull(facture, "facture");
        Objects.requireNonNull(denreeId, "denreeId");
        Objects.requireNonNull(designation, "designation");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(prix, "prix");
    }

    /** Clé de la ligne : « facture|denrée » (une denrée figure une fois par facture). */
    public String cle() {
        return facture.id() + "|" + denreeId;
    }
}
