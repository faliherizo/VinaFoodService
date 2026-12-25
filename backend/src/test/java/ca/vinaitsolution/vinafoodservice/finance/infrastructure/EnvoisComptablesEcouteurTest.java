package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeEmis;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.AchatFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeFactureeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FraicheurComptableFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeChargeEmise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeCreditEmise;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique;
import ca.vinaitsolution.vinafoodservice.finance.doublure.SourcesBudgetsFixes;
import ca.vinaitsolution.vinafoodservice.finance.doublure.SourcesControlePrixFixes;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.evenement.EnvoisComptablesEcouteur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.integration.adaptateur.FraicheurComptableFinanceAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FraicheurComptableVue;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Boîte d'envoi comptable vue de la finance (VF-27, I7, I9) : l'engagement d'une commande envoyée de valeur positive et chaque demande
 * de crédit ou de charge émise sont confiés au connecteur ; la fraîcheur des données comptables est relue sans type d'integration.
 */
class EnvoisComptablesEcouteurTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final List<EcritureComptableVue> programmees = new ArrayList<>();
    private final SourcesBudgetsFixes achats = new SourcesBudgetsFixes();
    private final SourcesControlePrixFixes commandes = new SourcesControlePrixFixes();
    private final ControlePrixFabrique.Destination destination = ControlePrixFabrique.Destination.nouvelle();
    private final EnvoisComptablesEcouteur ecouteur = new EnvoisComptablesEcouteur((tenant, ecriture) -> programmees.add(ecriture),
            new EnvoisComptablesEcouteur.Achats(achats, commandes), new EnvoisComptablesEcouteur.Contexte(
            new HorlogeReglable(Instant.parse("2026-12-01T15:00:00Z")), tenant -> "USD"));

    private UUID commandeDe(String valeur) {
        CommandeFactureeVue commande = commandes.commande("C-2026-0042", destination, Optional.empty(), "0");
        achats.acheter(commande.id(), new AchatFinanceVue("C-2026-0042", destination.site().valeur(), new BigDecimal(valeur),
                Optional.empty()));
        return commande.id();
    }

    @Test
    void doitEngagerLaValeurDUneCommandeEnvoyeeDansLaDeviseDeTenue() {
        // Arrange
        UUID commande = commandeDe("264.00");

        // Act
        ecouteur.engager(new BonDeCommandeEmis(locataire, commande, Optional.empty()));

        // Assert
        assertThat(programmees).containsExactly(new EcritureComptableVue(EcritureComptableVue.Nature.ENGAGEMENT,
                new EcritureComptableVue.PieceComptable(commande, "C-2026-0042", LocalDate.parse("2026-12-01")),
                new EcritureComptableVue.ImputationComptable(destination.site().valeur(), destination.fournisseur().valeur()),
                new EcritureComptableVue.SommeComptable(new BigDecimal("264.00"), "USD")));
    }

    @Test
    void doitNeRienEngagerPourUneCommandeSansValeurOuInconnue() {
        // Arrange
        UUID sansValeur = commandeDe("0");
        ecouteur.engager(new BonDeCommandeEmis(locataire, sansValeur, Optional.empty()));

        // Act
        ecouteur.engager(new BonDeCommandeEmis(locataire, UUID.randomUUID(), Optional.empty()));

        // Assert
        assertThat(programmees).isEmpty();
    }

    @Test
    void doitConfierLesDemandesDeCreditEtDeChargeEnMontantPositif() {
        // Arrange
        DemandeCreditEmise.Destinataire destinataire = new DemandeCreditEmise.Destinataire(destination.fournisseur().valeur(),
                destination.site().valeur());
        ecouteur.demanderCredit(new DemandeCreditEmise(locataire, UUID.randomUUID(), "CR-2026-0001", destinataire,
                new DemandeCreditEmise.Somme(new BigDecimal("-12.00"), "CAD"), Instant.parse("2026-12-01T23:30:00Z")));

        // Act
        ecouteur.demanderCharge(new DemandeChargeEmise(locataire, UUID.randomUUID(), "CH-2026-0001", destinataire,
                new DemandeCreditEmise.Somme(new BigDecimal("5.00"), "CAD"), Instant.parse("2026-12-02T16:30:00Z")));

        // Assert
        assertThat(programmees).extracting(EcritureComptableVue::nature, ecriture -> ecriture.piece().date(),
                ecriture -> ecriture.somme().montant()).containsExactly(
                org.assertj.core.groups.Tuple.tuple(EcritureComptableVue.Nature.DEMANDE_CREDIT, LocalDate.parse("2026-12-01"),
                        new BigDecimal("12.00")),
                org.assertj.core.groups.Tuple.tuple(EcritureComptableVue.Nature.DEMANDE_CHARGE, LocalDate.parse("2026-12-02"),
                        new BigDecimal("5.00")));
    }

    @Test
    void doitRelireLaFraicheurDesDonneesComptables() {
        // Arrange
        Instant le = Instant.parse("2026-12-01T06:00:00Z");
        FraicheurComptableFinanceAdaptateur adaptateur = new FraicheurComptableFinanceAdaptateur(tenant -> new FraicheurComptableVue(true,
                Optional.of(le), Optional.empty(), false));

        // Act
        FraicheurComptableFinanceVue fraicheur = adaptateur.fraicheur(locataire);

        // Assert
        assertThat(fraicheur).isEqualTo(new FraicheurComptableFinanceVue(true, Optional.of(le), Optional.empty(), false));
    }
}
