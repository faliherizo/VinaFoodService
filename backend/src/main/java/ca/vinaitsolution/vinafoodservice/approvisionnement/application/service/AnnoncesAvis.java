package ca.vinaitsolution.vinafoodservice.approvisionnement.application.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisDetailVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcartVue;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Ce que l'avis de livraison annonce pour un article commandé (VF-55 ; même règle que la saisie en ligne, VF-53) : le constat de l'avis
 * qui porte sur ce code produit donne la quantité annoncée, le lot et la péremption ; un article manquant est annoncé à zéro, sans lot
 * ni péremption ; une substitution nomme le code de l'article livré à la place. Rien n'est proposé si l'avis ne nomme pas l'article.
 */
public final class AnnoncesAvis {

    private static final String SUBSTITUTION = "SUBSTITUTION";

    private AnnoncesAvis() {
    }

    public static Optional<ReceptionHorsLigneVue.AnnonceAvis> pour(AvisDetailVue avis, String codeProduit) {
        return avis.ecarts().stream()
                .filter(ecart -> ecart.commandee().filter(commandee -> codeProduit.equals(commandee.codeProduit())).isPresent())
                .findFirst().map(ecart -> annonce(avis.avis().numero(), ecart));
    }

    private static ReceptionHorsLigneVue.AnnonceAvis annonce(String numeroAvis, EcartVue ecart) {
        return ecart.annoncee().map(annoncee -> new ReceptionHorsLigneVue.AnnonceAvis(numeroAvis, ecart.type(), annoncee.quantite(),
                        annoncee.lot(), annoncee.peremption(),
                        Optional.of(annoncee.codeProduit()).filter(code -> SUBSTITUTION.equals(ecart.type()))))
                .orElseGet(() -> new ReceptionHorsLigneVue.AnnonceAvis(numeroAvis, ecart.type(), BigDecimal.ZERO, Optional.empty(),
                        Optional.empty(), Optional.empty()));
    }
}
