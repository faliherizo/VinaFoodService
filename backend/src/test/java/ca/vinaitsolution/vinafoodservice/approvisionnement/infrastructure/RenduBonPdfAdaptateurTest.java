package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BonCommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.LigneCommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.pdf.adaptateur.RenduBonPdfAdaptateur;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Bon de commande en PDF accessible (VF-09, EF-37) : textes dans la langue demandée, lignes à zéro absentes, rendu reproductible. */
class RenduBonPdfAdaptateurTest {

    private static final LocalDate LUNDI = LocalDate.of(2026, 12, 7);

    private final RenduBonPdfAdaptateur rendu = new RenduBonPdfAdaptateur(messages());

    @Test
    void doitRedigerLeBonEnFrancaisSansLesLignesAZero() throws IOException {
        // Act
        byte[] pdf = rendu.rendre(new BonCommandeVue(commande(Optional.of("Distribution Nord")), "fr-CA"));

        // Assert
        String texte = texte(pdf);
        assertThat(texte).contains("Bon de commande C-2026-0007", "Fournisseur : Distribution Nord", "Livrer à : Camp boréal",
                "Poitrine de poulet", "N-44120", "89,50");
        assertThat(texte).doesNotContain("Lait 2 %");
    }

    @Test
    void doitRedigerLeBonEnAnglaisAvecLIdentifiantDUnFournisseurSansNom() throws IOException {
        // Arrange
        CommandeDetailVue commande = commande(Optional.empty());

        // Act
        byte[] pdf = rendu.rendre(new BonCommandeVue(commande, "en-CA"));

        // Assert
        assertThat(texte(pdf)).contains("Purchase order C-2026-0007", "Supplier: " + commande.commande().destination().fournisseurId(),
                "89.50");
    }

    @Test
    void doitNommerLeSeulAvenantCourantEtSonMotifEnTeteDuBonAmende() throws IOException {
        // Arrange
        CommandeDetailVue.Acte acte = new CommandeDetailVue.Acte("chef-essai", Instant.parse("2026-12-06T14:00:00Z"));
        CommandeDetailVue.Cycle cycle = new CommandeDetailVue.Cycle(2, Optional.empty(), Optional.empty(), List.of(),
                List.of(new CommandeDetailVue.AvenantVue(1, "Prix revu", acte, List.of()),
                        new CommandeDetailVue.AvenantVue(2, "Quantité corrigée", acte, List.of())));
        CommandeDetailVue origine = commande(Optional.of("Distribution Nord"));
        CommandeDetailVue amendee = new CommandeDetailVue(origine.commande(), origine.periode(), origine.suivi(), origine.lignes(), cycle);

        // Act
        byte[] pdf = rendu.rendre(new BonCommandeVue(amendee, "fr-CA"));

        // Assert
        assertThat(texte(pdf)).contains("Avenant 2", "Quantité corrigée").doesNotContain("Prix revu");
    }

    @Test
    void doitRendreLeMemeBonOctetPourOctet() {
        // Arrange
        BonCommandeVue bon = new BonCommandeVue(commande(Optional.of("Distribution Nord")), "fr-CA");

        // Act
        byte[] premier = rendu.rendre(bon);

        // Assert
        assertThat(rendu.rendre(bon)).isEqualTo(premier);
    }

    @Test
    void doitSignalerUnePoliceIntrouvable() {
        // Arrange
        RenduBonPdfAdaptateur sansPolices = new RenduBonPdfAdaptateur(messages(), "polices-absentes/");
        BonCommandeVue bon = new BonCommandeVue(commande(Optional.of("Distribution Nord")), "fr-CA");

        // Act & Assert
        assertThatExceptionOfType(UncheckedIOException.class).isThrownBy(() -> sansPolices.rendre(bon))
                .withMessageContaining("Police introuvable : NotoSans-Regular.ttf");
    }

    private static CommandeDetailVue commande(Optional<String> fournisseur) {
        CommandeVue vue = new CommandeVue(UUID.randomUUID(), "C-2026-0007", new CommandeVue.Destination(UUID.randomUUID(),
                Optional.of("Camp boréal"), UUID.randomUUID(), fournisseur), LUNDI, new CommandeVue.Bilan("ENVOYEE", new BigDecimal("179.00"), 2));
        CommandeDetailVue.Acte acte = new CommandeDetailVue.Acte("chef-essai", Instant.parse("2026-12-05T14:00:00Z"));
        CommandeDetailVue.Decision envoi = new CommandeDetailVue.Decision(Optional.of(acte), Optional.empty(),
                Optional.of(Instant.parse("2026-12-05T15:00:00Z")));
        return new CommandeDetailVue(vue, new CommandeDetailVue.Periode(LUNDI, LUNDI.plusDays(2)),
                new CommandeDetailVue.Suivi(2, acte, Optional.of(acte), envoi), List.of(ligne("Poitrine de poulet", "N-44120", "2"),
                ligne("Lait 2 %", "N-20410", "0")));
    }

    private static LigneCommandeVue ligne(String nom, String code, String quantite) {
        return new LigneCommandeVue(new LigneCommandeVue.Denree(UUID.randomUUID(), nom, UUID.randomUUID()),
                new LigneCommandeVue.Article(UUID.randomUUID(), code, "Caisse de 18 kg", new BigDecimal("18")),
                new LigneCommandeVue.Besoin(BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.TEN),
                new LigneCommandeVue.Commandee(BigDecimal.ONE, new BigDecimal(quantite), new BigDecimal("89.50"),
                        new BigDecimal(quantite).multiply(new BigDecimal("89.50"))));
    }

    private static String texte(byte[] octets) throws IOException {
        try (PDDocument pdf = Loader.loadPDF(octets)) {
            return new PDFTextStripper().getText(pdf);
        }
    }

    private static ResourceBundleMessageSource messages() {
        ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
        messages.setBasename("messages");
        messages.setDefaultEncoding("UTF-8");
        messages.setFallbackToSystemLocale(false);
        return messages;
    }
}
