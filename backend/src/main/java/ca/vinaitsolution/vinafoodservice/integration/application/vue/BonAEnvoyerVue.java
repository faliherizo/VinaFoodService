package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Bon de commande validé, remis par l'approvisionnement à la boîte d'envoi (port publié {@code EnvoisBons}, EF-37) : commande, numéro
 * (clé d'idempotence, avec l'avenant), fournisseur, site, date de livraison, lignes et numéro d'avenant (0 : bon d'origine ; VF-92).
 * Aucune donnée personnelle.
 */
public record BonAEnvoyerVue(UUID commande, String numero, UUID fournisseur, UUID site, LocalDate livraisonLe, List<LigneBonVue> lignes,
                             int avenant) {

    public BonAEnvoyerVue {
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(fournisseur, "fournisseur");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(livraisonLe, "livraisonLe");
        lignes = List.copyOf(lignes);
    }
}
