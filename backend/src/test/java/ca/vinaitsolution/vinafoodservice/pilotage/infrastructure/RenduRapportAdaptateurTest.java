package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ParametresRapportRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.RapportCoutsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.LigneRapportVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.RapportCoutsVue;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.ProductionPilotageContrat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LigneRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.export.adaptateur.RenduRapportAdaptateur;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Mise en forme d'un rapport (VF-24) : colonnes selon la comparaison et le type, libellé absent, coût partiel, langue. */
class RenduRapportAdaptateurTest {

    private static final LocalDate OCTOBRE = LocalDate.of(2026, 10, 10);
    private static final LocalDate NOVEMBRE = LocalDate.of(2026, 11, 10);
    private static final LocalDate FIN_OCTOBRE = LocalDate.of(2026, 10, 31);

    private final BancPilotage banc = new BancPilotage();
    private final RenduRapportAdaptateur rendu = new RenduRapportAdaptateur(messages());
    private final UUID poulet = UUID.randomUUID();

    @Test
    void doitComparerLesPertesSansColonnesDAttributionEtSignalerLeCoutPartielEnAnglais() {
        // Arrange
        banc.production.perdre(banc.locataire, new ProductionPilotageContrat.Perdu(banc.camp, NOVEMBRE, Optional.empty(), poulet,
                new ProductionPilotageContrat.Perdu.Detail(false, "Poulet cru", new BigDecimal("2"), Optional.empty(), false), ProductionPilotageContrat.Perdu.COMMUN));
        RapportCoutsVue rapport = rapport("PERTES", "RECETTE", Optional.of(NOVEMBRE));

        // Act
        String csv = new String(rendu.csv(rapport, "en-CA"), StandardCharsets.UTF_8);

        // Assert
        assertThat(csv).contains("Value of losses", "Period B", "Difference (%)", "Poulet cru", "Yes")
                .doesNotContain("Due to prices");
    }

    @Test
    void doitNommerUneLigneSansLibelleEtAttribuerZeroFauteDAttribution() {
        // Arrange
        banc.servir(banc.cafeteria, OCTOBRE, poulet, "4");
        banc.couts.fixer(banc.cafeteria, new BancPilotage.Couts.Jours(FIN_OCTOBRE, FIN_OCTOBRE), poulet, "1.00");
        RapportCoutsVue produit = rapport("SERVI", "PRESTATAIRE", Optional.of(NOVEMBRE));
        LigneRapportVue total = produit.total();
        LigneRapport sansAttribution = new LigneRapport(total.valeurs().a(), total.valeurs().b(), total.valeurs().ecart(),
                Optional.empty());
        RapportCoutsVue rapport = new RapportCoutsVue(produit.cadre(), new LigneRapportVue(Optional.empty(), Optional.empty(),
                sansAttribution, Optional.empty()), produit.lignes(), produit.explication());

        // Act
        String csv = new String(rendu.csv(rapport, "fr-CA"), StandardCharsets.UTF_8);

        // Assert
        assertThat(csv).contains("Sans prestataire").contains("Non");
        assertThat(csv.lines().filter(ligne -> ligne.startsWith("Total")).findFirst().orElseThrow()).endsWith(";0;0;0");
    }

    @Test
    void doitNommerLesPresencesDuCoutParConviveEtLesJoursPrevus() {
        // Arrange
        banc.presences.cedule(banc.locataire, banc.camp, 5, LocalDate.of(2026, 9, 1));
        RapportCoutsVue rapport = rapport("COUT_CONVIVE", "SITE", Optional.empty());

        // Act
        String csv = new String(rendu.csv(rapport, "fr-CA"), StandardCharsets.UTF_8);

        // Assert
        assertThat(csv).contains("Coût par convive", "Présences A", "Coût par convive A ($)",
                        "Jours comptés en présences prévues (sans présence réelle);31")
                .doesNotContain("Portions A");
    }

    @Test
    void doitRendreLesAchatsEnMontantSeul() {
        // Arrange
        RapportCoutsVue rapport = rapport("ACHATS", "FOURNISSEUR", Optional.of(NOVEMBRE));

        // Act
        String csv = new String(rendu.csv(rapport, "en-CA"), StandardCharsets.UTF_8);

        // Assert
        assertThat(csv).contains("Period B").doesNotContain("Portions", "Attendance", "Cost per");
    }

    @Test
    void doitRendreUnPdfArchivable() {
        // Arrange
        banc.servir(banc.camp, OCTOBRE, poulet, "1");
        RapportCoutsVue rapport = rapport("SERVI", "SITE", Optional.empty());

        // Act
        byte[] pdf = rendu.pdf(rapport, "fr-CA");

        // Assert
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }

    @Test
    void doitNommerLaCauseDePerteDansLePdfEnAnglais() throws IOException {
        // Arrange
        banc.production.perdre(banc.locataire, new ProductionPilotageContrat.Perdu(banc.camp, OCTOBRE, Optional.empty(), poulet,
                new ProductionPilotageContrat.Perdu.Detail(true, "Poulet", BigDecimal.ONE, Optional.of(BigDecimal.TEN), false),
                new ProductionPilotageContrat.Perdu.Classement(banc.retours, banc.refus)));
        RapportCoutsVue rapport = rapport("PERTES", "CAUSE", Optional.empty());

        // Act
        byte[] pdf = rendu.pdf(rapport, "en-CA");

        // Assert
        assertThat(texte(pdf)).contains("Loss cause", "Refus des usagers fr-CA");
    }

    private static String texte(byte[] pdf) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(document);
        }
    }

    private RapportCoutsVue rapport(String type, String axe, Optional<LocalDate> periodeB) {
        return banc.rapport().traiter(new RapportCoutsRequete(banc.locataire, new ParametresRapportRequete(Optional.of(type),
                Optional.of("MENSUELLE"), new ParametresRapportRequete.Periodes(Optional.of(OCTOBRE), periodeB), Optional.of(axe),
                Optional.empty()), new Pagination(1, 20), "fr-CA"));
    }

    private static ResourceBundleMessageSource messages() {
        ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
        messages.setBasename("messages");
        messages.setDefaultEncoding("UTF-8");
        messages.setFallbackToSystemLocale(false);
        return messages;
    }
}
