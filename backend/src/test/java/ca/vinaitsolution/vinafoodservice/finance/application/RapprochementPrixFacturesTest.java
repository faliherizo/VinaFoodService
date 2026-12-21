package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrixFacturesPublies;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ControleFactures;
import ca.vinaitsolution.vinafoodservice.finance.application.service.RapprochementPrixFactures;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeFactureeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrixFactureePublieVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourcePrixConvenu;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixMemoire;
import ca.vinaitsolution.vinafoodservice.finance.doublure.SourcesControlePrixFixes;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.JOUR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Rapprochement des prix facturés publié au pilotage (VF-60, EF-63) : seules les lignes d'une facture de la période, à un site demandé,
 * dont la réception est attestée et la référence un prix convenu au contrat, sont rendues avec le contrat, la tolérance et le jour de
 * livraison ; au-delà de la borne, la lecture échoue plutôt que de tronquer.
 */
class RapprochementPrixFacturesTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ControlePrixMemoire registres = new ControlePrixMemoire();
    private final SourcesControlePrixFixes sources = new SourcesControlePrixFixes();
    private final RapprochementPrixFactures rapprochement = new RapprochementPrixFactures(registres, new ControleFactures(sources, sources));
    private final ControlePrixFabrique.Destination nord = ControlePrixFabrique.Destination.nouvelle();
    private final CommandeFactureeVue attestee = sources.commande("C-2026-0004", nord, Optional.of(JOUR.minusDays(2)), "3");

    RapprochementPrixFacturesTest() {
        sources.convenirAuContrat(attestee, "88", new BigDecimal("2"), "CA-2026-014");
    }

    private FactureFournisseur facture(String numero, CommandeFactureeVue commande, LocalDate date, String prix) {
        FactureFournisseur.Entete gabarit = ControlePrixFabrique.entete(numero, date, new ControlePrixFabrique.Destination(
                new FournisseurId(commande.fournisseurId()), new SiteId(commande.siteId())));
        FactureFournisseur saisie = ControlePrixFabrique.facture(locataire, new FactureFournisseur.Entete(gabarit.emission(),
                gabarit.fournisseur(), gabarit.fournisseurNom(), gabarit.site(), new CommandeRattachee(commande.id(), commande.numero()),
                gabarit.devise()), List.of(ControlePrixFabrique.ligne(new DenreeId(commande.articles().getFirst().denreeId()), "3", prix)));
        registres.ajouter(saisie);
        return saisie;
    }

    private PrixFacturesPublies.Demande demande(Set<UUID> sites) {
        return new PrixFacturesPublies.Demande(sites, JOUR.minusDays(13), JOUR);
    }

    @Test
    void doitRendreLaLigneRapprocheeAvecSonContratSaToleranceEtSonJourDeLivraison() {
        // Arrange
        FactureFournisseur saisie = facture("F-2026-0042", attestee, JOUR, "92");

        // Act
        Map<UUID, List<PrixFactureePublieVue>> lignes = rapprochement.lignes(locataire, demande(Set.of(nord.site().valeur())));

        // Assert
        assertThat(lignes).containsOnlyKeys(nord.site().valeur());
        assertThat(lignes.get(nord.site().valeur())).singleElement().satisfies(ligne -> {
            assertThat(ligne.facture()).isEqualTo(new PrixFactureePublieVue.Facture(saisie.id().valeur(), "F-2026-0042", JOUR,
                    "Distribution Nord (fictive)", "C-2026-0004", JOUR.minusDays(2)));
            assertThat(ligne.denreeId()).isEqualTo(attestee.articles().getFirst().denreeId());
            assertThat(ligne.designation()).isEqualTo(ControlePrixFabrique.POULET);
            assertThat(ligne.quantite()).isEqualByComparingTo("3");
            assertThat(ligne.prix().facture()).isEqualByComparingTo("92");
            assertThat(ligne.prix().convenu()).isEqualByComparingTo("88");
            assertThat(ligne.prix().toleranceAccord()).isEqualByComparingTo("2");
            assertThat(ligne.prix().accord()).isEqualTo("CA-2026-014");
        });
        assertThat(sources.achats()).singleElement().satisfies(achat -> assertThat(achat.jour()).isEqualTo(JOUR.minusDays(2)));
    }

    @Test
    void doitEcarterUneReceptionNonAttesteeUnPrixDeListeUneCommandeInconnueEtUnSiteNonDemande() {
        // Arrange
        facture("F-1", sources.commande("C-2026-0005", nord, Optional.empty(), "0"), JOUR, "92");
        CommandeFactureeVue auPrixDeListe = sources.commande("C-2026-0006", nord, Optional.of(JOUR), "3");
        sources.convenir(auPrixDeListe, "21.40", SourcePrixConvenu.LISTE_PRIX, Optional.empty());
        facture("F-2", auPrixDeListe, JOUR, "30");
        CommandeFactureeVue inconnue = new CommandeFactureeVue(UUID.randomUUID(), "C-2026-0099", nord.site().valeur(),
                nord.fournisseur().valeur(), Optional.empty(), attestee.articles());
        facture("F-3", inconnue, JOUR, "92");
        CommandeFactureeVue ailleurs = sources.commande("C-2026-0007", ControlePrixFabrique.Destination.nouvelle(), Optional.of(JOUR), "3");
        sources.convenirAuContrat(ailleurs, "88", BigDecimal.ONE, "CA-2026-015");
        facture("F-4", ailleurs, JOUR, "99");
        facture("F-5", attestee, JOUR.minusDays(20), "99");

        // Act
        Map<UUID, List<PrixFactureePublieVue>> lignes = rapprochement.lignes(locataire, demande(Set.of(nord.site().valeur())));

        // Assert
        assertThat(lignes).isEmpty();
        assertThat(rapprochement.lignes(locataire, demande(Set.of()))).isEmpty();
        assertThat(rapprochement.lignes(new LocataireId(UUID.randomUUID()), demande(Set.of(nord.site().valeur())))).isEmpty();
    }

    @Test
    void doitRapprocherParLotsAuDelaDeTroisCentsFactures() {
        // Arrange
        IntStream.rangeClosed(1, 301).forEach(rang -> facture("F-%04d".formatted(rang), attestee, JOUR, "92"));

        // Act
        Map<UUID, List<PrixFactureePublieVue>> lignes = rapprochement.lignes(locataire, demande(Set.of(nord.site().valeur())));

        // Assert
        assertThat(lignes.get(nord.site().valeur())).hasSize(301);
    }

    @Test
    void doitRefuserUneLectureAuDelaDeLaBornePlutotQueDeTronquer() {
        // Arrange
        IntStream.rangeClosed(1, PrixFacturesPublies.FACTURES_MAX + 1).forEach(rang -> facture("F-%05d".formatted(rang), attestee, JOUR,
                "92"));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> rapprochement.lignes(locataire, demande(Set.of(nord.site().valeur()))))
                .withMessageContaining("1500");
    }
}
