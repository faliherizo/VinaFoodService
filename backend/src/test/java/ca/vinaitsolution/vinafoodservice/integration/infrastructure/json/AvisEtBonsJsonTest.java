package ca.vinaitsolution.vinafoodservice.integration.infrastructure.json;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BonAEnvoyerVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneBonVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProduit;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroLotAnnonce;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.json.adaptateur.ContenusBonsAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.json.adaptateur.LectureAvisLivraisonAdaptateur;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Schéma strict de l'avis de livraison entrant (OWASP API8, ADR 0158) et bon JSON transmis (ADR 0157). Données FICTIVES. */
class AvisEtBonsJsonTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final LectureAvisLivraisonAdaptateur lecture = new LectureAvisLivraisonAdaptateur(JSON);

    @Test
    void doitLireUnAvisCompletAvecSubstitutionEtDate() {
        // Arrange
        byte[] corps = octets("{\"numeroAvis\":\"ASN-1\",\"numeroCommande\":\"C-2026-0042\",\"livraisonPrevue\":\"2026-12-08\","
                + "\"lignes\":[{\"codeProduit\":\"DN-1\",\"quantite\":2.5},{\"codeProduit\":\"DN-2\",\"quantite\":1,\"remplace\":\"DN-3\"}]}");

        // Act
        ContenuAvis avis = lecture.lire(corps);

        // Assert
        assertThat(avis.numero().valeur()).isEqualTo("ASN-1");
        assertThat(avis.numeroCommande()).isEqualTo("C-2026-0042");
        assertThat(avis.livraisonPrevue()).contains(LocalDate.of(2026, 12, 8));
        assertThat(avis.lignes()).extracting(ligne -> ligne.code().valeur(), ligne -> ligne.quantite(), ligne -> ligne.remplace())
                .containsExactly(org.assertj.core.groups.Tuple.tuple("DN-1", new BigDecimal("2.5"), Optional.empty()),
                        org.assertj.core.groups.Tuple.tuple("DN-2", BigDecimal.ONE, Optional.of(new CodeProduit("DN-3"))));
    }

    @Test
    void doitLireLeLotEtLaPeremptionAnnoncesParLigne() {
        // Arrange
        byte[] corps = octets("{\"numeroAvis\":\"ASN-1\",\"numeroCommande\":\"C-2026-0042\",\"lignes\":["
                + "{\"codeProduit\":\"DN-1\",\"quantite\":2,\"lot\":\"L-2611\",\"peremption\":\"2027-01-15\"},"
                + "{\"codeProduit\":\"DN-2\",\"quantite\":1,\"lot\":null,\"peremption\":null}]}");

        // Act
        ContenuAvis avis = lecture.lire(corps);

        // Assert
        assertThat(avis.lignes()).extracting(LigneAvis::tracabilite).containsExactly(new LigneAvis.Tracabilite(
                Optional.of(new NumeroLotAnnonce("L-2611")), Optional.of(LocalDate.of(2027, 1, 15))), LigneAvis.Tracabilite.AUCUNE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"codeProduit\":\"DN-1\",\"quantite\":1,\"peremption\":\"15 janvier\"}",
            "{\"codeProduit\":\"DN-1\",\"quantite\":1,\"peremption\":20270115}",
            "{\"codeProduit\":\"DN-1\",\"quantite\":1,\"lot\":12}"})
    void doitRefuserUneTracabiliteIllisible(String ligne) {
        // Arrange
        byte[] corps = octets("{\"numeroAvis\":\"A\",\"numeroCommande\":\"C-2026-0042\",\"lignes\":[" + ligne + "]}");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> lecture.lire(corps))
                .satisfies(refus -> assertThat(refus.erreurs()).extracting("code").containsExactly("integration.echanges.avis-illisible"));
    }

    @Test
    void doitRefuserUnLotMalForme() {
        // Arrange
        byte[] corps = octets("{\"numeroAvis\":\"A\",\"numeroCommande\":\"C-2026-0042\",\"lignes\":["
                + "{\"codeProduit\":\"DN-1\",\"quantite\":1,\"lot\":\"<script>\"}]}");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> lecture.lire(corps))
                .satisfies(refus -> assertThat(refus.erreurs()).extracting("champ", "code")
                        .containsExactly(org.assertj.core.groups.Tuple.tuple("lot", "integration.echanges.avis-lot-invalide")));
    }

    @Test
    void doitLireUnAvisSansDateNiChampNul() {
        // Arrange
        byte[] corps = octets("{\"numeroAvis\":\"ASN-1\",\"numeroCommande\":\"C-2026-0042\",\"livraisonPrevue\":null,"
                + "\"lignes\":[{\"codeProduit\":\"DN-1\",\"quantite\":1}]}");

        // Act
        ContenuAvis avis = lecture.lire(corps);

        // Assert
        assertThat(avis.livraisonPrevue()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "pas du json", "[]", "{\"numeroAvis\":\"A\",\"lignes\":[],\"inconnu\":1}", "{\"numeroAvis\":\"A\"}",
            "{\"numeroAvis\":\"A\",\"lignes\":{}}", "{\"numeroAvis\":\"A\",\"lignes\":[1]}",
            "{\"numeroAvis\":\"A\",\"lignes\":[{\"codeProduit\":\"DN-1\",\"quantite\":1,\"prix\":2}]}",
            "{\"numeroAvis\":\"A\",\"lignes\":[{\"codeProduit\":\"DN-1\",\"quantite\":\"1\"}]}",
            "{\"numeroAvis\":7,\"lignes\":[{\"codeProduit\":\"DN-1\",\"quantite\":1}]}",
            "{\"numeroAvis\":\"A\",\"livraisonPrevue\":\"8 décembre\",\"lignes\":[{\"codeProduit\":\"DN-1\",\"quantite\":1}]}"})
    void doitRefuserUnAvisHorsDuSchema(String corps) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> lecture.lire(octets(corps)))
                .satisfies(refus -> assertThat(refus.erreurs()).extracting("code").containsExactly("integration.echanges.avis-illisible"));
    }

    @Test
    void doitRefuserUnAvisTropLong() {
        // Arrange
        byte[] corps = new byte[LectureAvisLivraisonAdaptateur.TAILLE_MAXIMALE + 1];

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> lecture.lire(corps));
    }

    @Test
    void doitPorterLeNumeroDAvenantDansLeBonDUnAvenant() {
        // Arrange
        BonAEnvoyerVue bon = new BonAEnvoyerVue(UUID.randomUUID(), "C-2026-0042", UUID.randomUUID(), UUID.randomUUID(),
                LocalDate.of(2026, 12, 8), List.of(new LigneBonVue("DN-44120", "Poitrine de poulet", "Caisse", new BigDecimal("2"),
                new BigDecimal("88.00"))), 2);

        // Act
        String json = new ContenusBonsAdaptateur(JSON).rediger(bon);

        // Assert
        assertThat(json).startsWith("{\"numeroCommande\":\"C-2026-0042\",\"avenant\":2,\"livraisonLe\":\"2026-12-08\"");
    }

    @Test
    void doitRedigerLeBonSansSiteNiTotal() {
        // Arrange
        BonAEnvoyerVue bon = new BonAEnvoyerVue(UUID.randomUUID(), "C-2026-0042", UUID.randomUUID(), UUID.randomUUID(),
                LocalDate.of(2026, 12, 8), List.of(new LigneBonVue("DN-44120", "Poitrine de poulet", "Caisse", new BigDecimal("3"),
                new BigDecimal("88.00"))), 0);

        // Act
        String json = new ContenusBonsAdaptateur(JSON).rediger(bon);

        // Assert
        assertThat(json).isEqualTo("{\"numeroCommande\":\"C-2026-0042\",\"livraisonLe\":\"2026-12-08\",\"lignes\":[{\"codeProduit\":"
                + "\"DN-44120\",\"description\":\"Poitrine de poulet\",\"format\":\"Caisse\",\"quantite\":3,\"prixUnitaire\":88.00}]}");
    }

    private static byte[] octets(String texte) {
        return texte.getBytes(StandardCharsets.UTF_8);
    }
}
