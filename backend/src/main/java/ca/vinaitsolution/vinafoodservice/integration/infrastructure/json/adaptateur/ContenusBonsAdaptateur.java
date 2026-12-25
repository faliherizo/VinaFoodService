package ca.vinaitsolution.vinafoodservice.integration.infrastructure.json.adaptateur;

import ca.vinaitsolution.vinafoodservice.integration.application.port.ContenusBons;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BonAEnvoyerVue;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;

/**
 * Bon transmis par API, au format JSON documenté (ADR 0157) : numéro de commande (aussi clé d'idempotence), numéro d'avenant (0 : bon
 * d'origine ; VF-92 : un avenant remplace le bon précédent), date de livraison et lignes
 * (code produit, description, format, quantité en unités de commande, prix unitaire convenu). Ni site nommé, ni personne, ni montant total.
 */
public class ContenusBonsAdaptateur implements ContenusBons {

    private final JsonMapper json;

    /** Bon transmis. */
    record BonJson(String numeroCommande, int avenant, String livraisonLe, List<LigneJson> lignes) {
    }

    /** Ligne transmise. */
    record LigneJson(String codeProduit, String description, String format, BigDecimal quantite, BigDecimal prixUnitaire) {
    }

    public ContenusBonsAdaptateur(JsonMapper json) {
        this.json = json;
    }

    @Override
    public String rediger(BonAEnvoyerVue bon) {
        return json.writeValueAsString(new BonJson(bon.numero(), bon.avenant(), bon.livraisonLe().toString(), bon.lignes().stream()
                .map(ligne -> new LigneJson(ligne.codeProduit(), ligne.denree(), ligne.format(), ligne.quantite(), ligne.prix())).toList()));
    }
}
