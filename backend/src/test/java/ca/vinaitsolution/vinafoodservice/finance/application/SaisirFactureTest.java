package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirFactureCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirFactureGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeFactureeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FactureSaisieVue;
import ca.vinaitsolution.vinafoodservice.finance.application.service.TauxEnVigueur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TauxChange;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceTaux;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxApplique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxChangeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.CommandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ControleHorsPortee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BancControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.ACHETEUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.JOUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Saisie d'une facture fournisseur rattachée à une commande envoyée (VF-21, EF-43), convertie dans la devise de tenue (VF-44). */
class SaisirFactureTest {

    private final BancControlePrix banc = new BancControlePrix();
    private final ControlePrixFabrique.Destination destination = ControlePrixFabrique.Destination.nouvelle();
    private final CommandeFactureeVue commande = banc.sources.commande("C-2026-0004", destination, Optional.of(JOUR), "3");
    private final UUID poulet = commande.articles().getFirst().denreeId();

    private SaisirFactureCommande saisie(Optional<String> numero, Optional<LocalDate> date, Optional<String> devise,
                                         List<SaisirFactureCommande.Ligne> lignes) {
        return new SaisirFactureCommande(banc.locataire, new SaisirFactureCommande.Entete(numero, date, Optional.of(" C-2026-0004 "),
                devise), lignes, ACHETEUR);
    }

    private SaisirFactureCommande.Ligne ligne(UUID denree, String quantite, String prix) {
        return new SaisirFactureCommande.Ligne(Optional.ofNullable(denree), Optional.ofNullable(quantite).map(BigDecimal::new),
                Optional.ofNullable(prix).map(BigDecimal::new));
    }

    @Test
    void doitEnregistrerLaFactureAvecLeFournisseurLeSiteEtLaCommandeDeLAchat() {
        // Arrange
        banc.sources.nommer(destination.fournisseur(), "Distribution Nord (fictive)");
        SaisirFactureGestionnaire gestionnaire = banc.saisir();

        // Act
        FactureSaisieVue saisie = gestionnaire.traiter(saisie(Optional.of("F-2026-0001"), Optional.of(JOUR), Optional.empty(),
                List.of(ligne(poulet, "3", "92"))));

        // Assert
        assertThat(banc.registres.charger(banc.locataire, new FactureId(saisie.id()))).get().satisfies(facture -> {
            FactureFournisseur.Entete entete = facture.entete();
            assertThat(entete.emission().numero()).isEqualTo(new NumeroFacture("F-2026-0001"));
            assertThat(entete.fournisseur()).isEqualTo(destination.fournisseur());
            assertThat(entete.fournisseurNom()).isEqualTo("Distribution Nord (fictive)");
            assertThat(entete.site()).isEqualTo(destination.site());
            assertThat(entete.commande().id()).isEqualTo(commande.id());
            assertThat(entete.devise()).isEqualTo(Devise.CAD);
            assertThat(facture.lignes()).singleElement().satisfies(ligne -> {
                assertThat(ligne.designation()).isEqualTo(ControlePrixFabrique.POULET);
                assertThat(ligne.prix()).isEqualByComparingTo("92");
            });
            assertThat(facture.saisie().par()).isEqualTo(ACHETEUR);
        });
    }

    @Test
    void doitRetenirLeNumeroDeCommandeQuandLeFournisseurEstSansNomEtAppliquerLeTauxEnVigueurAUneFactureEtrangere() {
        // Arrange
        banc.taux.ajouter(taux("USD", JOUR.minusDays(10), "1.30", 0));
        banc.taux.ajouter(taux("USD", JOUR.minusDays(2), "1.35", 0));
        banc.taux.ajouter(taux("USD", JOUR.minusDays(2), "1.36", 60));
        banc.taux.ajouter(taux("USD", JOUR.plusDays(1), "1.50", 0));
        SaisirFactureGestionnaire gestionnaire = banc.saisir();

        // Act
        FactureSaisieVue saisie = gestionnaire.traiter(saisie(Optional.of("F-2026-0002"), Optional.of(JOUR), Optional.of("USD"),
                List.of(ligne(poulet, "3", "92"))));

        // Assert
        assertThat(banc.registres.charger(banc.locataire, new FactureId(saisie.id()))).get().satisfies(facture -> {
            assertThat(facture.entete().fournisseurNom()).isEqualTo("C-2026-0004");
            assertThat(facture.entete().devise()).isEqualTo(new Devise("USD"));
            assertThat(facture.taux()).isEqualTo(new TauxApplique(new Devise("USD"), Devise.CAD, JOUR.minusDays(2), q("1.36")));
            assertThat(facture.montant()).isEqualByComparingTo("276.00");
            assertThat(facture.montantTenue()).isEqualByComparingTo("375.36");
        });
    }

    @Test
    void doitRefuserUneFactureEtrangereSansTauxEnVigueurASaDate() {
        // Arrange
        banc.taux.ajouter(taux("USD", JOUR.plusDays(1), "1.35", 0));
        banc.taux.ajouter(taux("EUR", JOUR.minusDays(1), "1.50", 0));
        SaisirFactureCommande usd = saisie(Optional.of("F-2026-0003"), Optional.of(JOUR), Optional.of("USD"), List.of(ligne(poulet, "3", "92")));

        // Act
        Throwable refus = catchThrowable(() -> banc.saisir().traiter(usd));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("devise", TauxEnVigueur.INTROUVABLE)));
        assertThat(banc.registres.factures()).isEmpty();
        assertThat(banc.evenements).isEmpty();
    }

    @Test
    void doitRetenirLaDeviseDeTenueSansDeviseSaisieEtNeConvertirAucuneFactureDansCetteDevise() {
        // Arrange
        banc.tenirEn("USD");

        // Act
        FactureSaisieVue saisie = banc.saisir().traiter(saisie(Optional.of("F-2026-0004"), Optional.of(JOUR), Optional.empty(),
                List.of(ligne(poulet, "3", "92"))));

        // Assert
        assertThat(banc.registres.charger(banc.locataire, new FactureId(saisie.id()))).get().satisfies(facture -> {
            assertThat(facture.entete().devise()).isEqualTo(new Devise("USD"));
            assertThat(facture.taux()).isEqualTo(TauxApplique.identite(new Devise("USD"), JOUR));
        });
    }

    private TauxChange taux(String devise, LocalDate date, String valeur, long secondes) {
        return new TauxChange(new TauxChangeId(UUID.randomUUID()), banc.locataire, new Devise(devise), date, q(valeur),
                new TauxChange.Origine(SourceTaux.SAISIE, new Acte(ACHETEUR, ControlePrixFabrique.LE.plusSeconds(secondes))));
    }

    @Test
    void doitNommerToutesLesErreursDeSaisieEnUneFois() {
        // Arrange
        SaisirFactureCommande invalide = saisie(Optional.of("<>"), Optional.of(JOUR.plusDays(30)), Optional.of("cad"),
                List.of(ligne(UUID.randomUUID(), "3", "92"), ligne(null, "0", "92"), ligne(poulet, "3", null)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.saisir().traiter(invalide))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(
                        new ErreurChamp("numero", NumeroFacture.INVALIDE),
                        new ErreurChamp("devise", Devise.INVALIDE),
                        new ErreurChamp("lignes[0].denreeId", SaisirFactureGestionnaire.DENREE_INVALIDE),
                        new ErreurChamp("lignes[1].denreeId", SaisirFactureGestionnaire.DENREE_INVALIDE),
                        new ErreurChamp("dateFacture", FactureFournisseur.DATE_INVALIDE),
                        new ErreurChamp("lignes[1].quantiteFacturee", FactureFournisseur.QUANTITE_INVALIDE),
                        new ErreurChamp("lignes[2].prixFacture", FactureFournisseur.PRIX_INVALIDE));
    }

    @Test
    void doitExigerLeNumeroDeLaCommandeFacturee() {
        // Arrange
        SaisirFactureCommande sansCommande = new SaisirFactureCommande(banc.locataire, new SaisirFactureCommande.Entete(Optional.of("F-1"),
                Optional.of(JOUR), Optional.of("  "), Optional.empty()), List.of(ligne(poulet, "3", "92")), ACHETEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.saisir().traiter(sansCommande))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("commandeNumero", SaisirFactureGestionnaire.COMMANDE_REQUISE));
    }

    @Test
    void doitTenirPourIntrouvableUneCommandeHorsDeLaPorteeDeSaisie() {
        // Arrange
        banc.restreindre(PermissionControlePrix.SAISIR, UUID.randomUUID());
        SaisirFactureCommande valide = saisie(Optional.of("F-3"), Optional.of(JOUR), Optional.empty(), List.of(ligne(poulet, "3", "92")));

        // Act & Assert
        assertThatExceptionOfType(CommandeIntrouvable.class).isThrownBy(() -> banc.saisir().traiter(valide));
    }

    @Test
    void doitRefuserLaSaisieSansLaPermission() {
        // Arrange
        banc.restreindre(PermissionControlePrix.SAISIR);
        SaisirFactureCommande valide = saisie(Optional.of("F-4"), Optional.of(JOUR), Optional.empty(), List.of(ligne(poulet, "3", "92")));

        // Act & Assert
        assertThatExceptionOfType(ControleHorsPortee.class).isThrownBy(() -> banc.saisir().traiter(valide));
    }

    @Test
    void doitRefuserUnePrixAuDelaDesBornes() {
        // Arrange
        SaisirFactureCommande invalide = saisie(Optional.of("F-5"), Optional.of(JOUR), Optional.empty(),
                List.of(ligne(poulet, "3", q("1000000.01").toPlainString())));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.saisir().traiter(invalide))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("lignes[0].prixFacture", FactureFournisseur.PRIX_INVALIDE));
    }
}
