package ca.vinaitsolution.vinafoodservice.approvisionnement.application;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AnnoncesAvis;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisDetailVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisResumeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcartVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Ce que l'avis de livraison annonce pour un article téléchargé sur la tablette (VF-55) : même règle que la saisie en ligne. */
class AnnoncesAvisTest {

    private static final LocalDate PEREMPTION = LocalDate.of(2027, 1, 15);

    private static AvisDetailVue avis(EcartVue... ecarts) {
        AvisResumeVue resume = new AvisResumeVue(UUID.randomUUID(), "ASN-55", UUID.randomUUID(),
                new AvisResumeVue.Commande(UUID.randomUUID(), "C-2026-0003", UUID.randomUUID()), Instant.EPOCH, ecarts.length);
        return new AvisDetailVue(resume, Optional.empty(), false, List.of(ecarts));
    }

    private static EcartVue ecart(String type, String commande, Optional<EcartVue.Annoncee> annoncee) {
        return new EcartVue(type, Optional.of(new EcartVue.Commandee(commande, "Poulet", "Caisse 18 kg", BigDecimal.ONE)), annoncee,
                BigDecimal.ZERO);
    }

    private static Optional<EcartVue.Annoncee> annoncee(String code, String quantite, Optional<String> lot) {
        return Optional.of(new EcartVue.Annoncee(code, new BigDecimal(quantite), lot, Optional.of(PEREMPTION)));
    }

    @Test
    void doitProposerLaQuantiteLeLotEtLaPeremptionAnnoncesPourLArticle() {
        // Arrange
        AvisDetailVue avis = avis(ecart("CONFORME", "DN-20410", annoncee("DN-20410", "1", Optional.empty())),
                ecart("QUANTITE", "DN-44120", annoncee("DN-44120", "0.5", Optional.of("L-2611"))));

        // Act
        Optional<ReceptionHorsLigneVue.AnnonceAvis> annonce = AnnoncesAvis.pour(avis, "DN-44120");

        // Assert
        assertThat(annonce).contains(new ReceptionHorsLigneVue.AnnonceAvis("ASN-55", "QUANTITE", new BigDecimal("0.5"),
                Optional.of("L-2611"), Optional.of(PEREMPTION), Optional.empty()));
    }

    @Test
    void doitProposerZeroSansLotNiPeremptionPourUnArticleManquant() {
        // Arrange
        AvisDetailVue avis = avis(ecart("MANQUANT", "DN-44120", Optional.empty()));

        // Act
        Optional<ReceptionHorsLigneVue.AnnonceAvis> annonce = AnnoncesAvis.pour(avis, "DN-44120");

        // Assert
        assertThat(annonce).contains(new ReceptionHorsLigneVue.AnnonceAvis("ASN-55", "MANQUANT", BigDecimal.ZERO, Optional.empty(),
                Optional.empty(), Optional.empty()));
    }

    @Test
    void doitNommerLArticleLivreALaPlaceDUneSubstitution() {
        // Arrange
        AvisDetailVue avis = avis(ecart("SUBSTITUTION", "DN-44120", annoncee("DN-44199", "1", Optional.of("L-9"))));

        // Act
        Optional<ReceptionHorsLigneVue.AnnonceAvis> annonce = AnnoncesAvis.pour(avis, "DN-44120");

        // Assert
        assertThat(annonce).map(ReceptionHorsLigneVue.AnnonceAvis::codeSubstitut).contains(Optional.of("DN-44199"));
    }

    @Test
    void doitNeRienProposerQuandLAvisNeNommePasLArticle() {
        // Arrange
        AvisDetailVue avis = avis(new EcartVue("NON_COMMANDE", Optional.empty(), annoncee("DN-77777", "2", Optional.empty()),
                BigDecimal.TWO), ecart("CONFORME", "DN-20410", annoncee("DN-20410", "1", Optional.empty())));

        // Act
        Optional<ReceptionHorsLigneVue.AnnonceAvis> annonce = AnnoncesAvis.pour(avis, "DN-44120");

        // Assert
        assertThat(annonce).isEmpty();
    }
}
