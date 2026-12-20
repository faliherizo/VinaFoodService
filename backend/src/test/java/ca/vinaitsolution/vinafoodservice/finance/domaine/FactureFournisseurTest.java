package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.ControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneControlee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrixReference;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReceptionConstatee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourcePrixConvenu;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.StatutLigneControlee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxApplique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ToleranceEcart;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeRattachee;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.ACHETEUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.JOUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.LE;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.POULET;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Saisie d'une facture fournisseur : validations par champ, semaine, montant et contrôle de ses lignes (VF-21, EF-43). */
class FactureFournisseurTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());

    private static FactureFournisseur.LigneSaisie saisie(DenreeId denree, String quantite, String prix) {
        return new FactureFournisseur.LigneSaisie(denree, POULET, Optional.ofNullable(quantite).map(BigDecimal::new),
                Optional.ofNullable(prix).map(BigDecimal::new));
    }

    private static FactureFournisseur.Saisie saisies(List<FactureFournisseur.LigneSaisie> lignes) {
        return new FactureFournisseur.Saisie(new Acte(ACHETEUR, LE), JOUR.plusDays(1), lignes);
    }

    private static FactureFournisseur.Entete entete() {
        return ControlePrixFabrique.entete("F-2026-0001", JOUR, ControlePrixFabrique.Destination.nouvelle());
    }

    @Test
    void doitSaisirUneFactureValideEtEnDonnerLaSemaineEtLeMontant() {
        // Arrange
        FactureFournisseur.Saisie saisie = saisies(List.of(saisie(ControlePrixFabrique.denree(), "3", "92"),
                saisie(ControlePrixFabrique.denree(), "1.5", "10.3333")));

        // Act
        FactureFournisseur facture = FactureFournisseur.saisir(new FactureFournisseur.Identite(new FactureId(UUID.randomUUID()), LOCATAIRE), entete(), saisie,
                TauxApplique.identite(Devise.CAD, JOUR));

        // Assert
        assertThat(facture.lignes()).hasSize(2);
        assertThat(facture.saisie()).isEqualTo(new Acte(ACHETEUR, LE));
        assertThat(facture.semaine()).isEqualTo(new SemaineIso(2026, 49));
        assertThat(facture.montant()).isEqualByComparingTo("291.50");
    }

    @Test
    void doitNommerChaqueQuantiteEtChaquePrixInvalidesParRang() {
        // Arrange
        FactureFournisseur.Saisie saisie = saisies(List.of(saisie(ControlePrixFabrique.denree(), null, "92"),
                saisie(ControlePrixFabrique.denree(), "3", "0"), saisie(ControlePrixFabrique.denree(), "1.0001", "1.00001")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> FactureFournisseur.saisir(new FactureFournisseur.Identite(new FactureId(UUID.randomUUID()), LOCATAIRE), entete(), saisie,
                TauxApplique.identite(Devise.CAD, JOUR)))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(
                        new ErreurChamp("lignes[0].quantiteFacturee", FactureFournisseur.QUANTITE_INVALIDE),
                        new ErreurChamp("lignes[1].prixFacture", FactureFournisseur.PRIX_INVALIDE),
                        new ErreurChamp("lignes[2].quantiteFacturee", FactureFournisseur.QUANTITE_INVALIDE),
                        new ErreurChamp("lignes[2].prixFacture", FactureFournisseur.PRIX_INVALIDE));
    }

    @Test
    void doitRefuserUneDateManquanteOuPosterieureAAujourdhui() {
        // Arrange
        FactureFournisseur.Saisie saisie = saisies(List.of(saisie(ControlePrixFabrique.denree(), "3", "92")));

        // Act
        List<ErreurChamp> manquante = FactureFournisseur.verifier(Optional.empty(), saisie);

        // Assert
        assertThat(manquante).containsExactly(new ErreurChamp("dateFacture", FactureFournisseur.DATE_INVALIDE));
        assertThat(FactureFournisseur.verifier(Optional.of(JOUR.plusDays(2)), saisie))
                .containsExactly(new ErreurChamp("dateFacture", FactureFournisseur.DATE_INVALIDE));
        assertThat(FactureFournisseur.verifier(Optional.of(JOUR.plusDays(1)), saisie)).isEmpty();
    }

    @Test
    void doitRefuserUneFactureSansLigneTropLongueOuQuiRepeteUneDenree() {
        // Arrange
        DenreeId denree = ControlePrixFabrique.denree();
        ErreurChamp attendue = new ErreurChamp("lignes", FactureFournisseur.LIGNES_INVALIDES);

        // Act
        List<ErreurChamp> vide = FactureFournisseur.verifier(Optional.of(JOUR), saisies(List.of()));

        // Assert
        assertThat(vide).containsExactly(attendue);
        assertThat(FactureFournisseur.verifier(Optional.of(JOUR), saisies(List.of(saisie(denree, "1", "1"), saisie(denree, "2", "2")))))
                .containsExactly(attendue);
        assertThat(FactureFournisseur.verifier(Optional.of(JOUR), saisies(Collections.nCopies(FactureFournisseur.LIGNES_MAX + 1, 0)
                .stream().map(rang -> saisie(ControlePrixFabrique.denree(), "1", "1")).toList()))).containsExactly(attendue);
    }

    @Test
    void doitControlerChaqueLigneAvecLePrixDeSaDenree() {
        // Arrange
        DenreeId avecPrix = ControlePrixFabrique.denree();
        DenreeId sansPrix = ControlePrixFabrique.denree();
        FactureFournisseur facture = ControlePrixFabrique.facture(LOCATAIRE, entete(), List.of(ControlePrixFabrique.ligne(avecPrix, "3", "92"),
                ControlePrixFabrique.ligne(sansPrix, "1", "5")));
        ReceptionConstatee reception = new ReceptionConstatee(true, Optional.of(JOUR), Map.of(avecPrix, q("3"), sansPrix, q("1")));

        // Act
        List<LigneControlee> lignes = facture.controler(new ControlePrix(ToleranceEcart.AUCUNE), reception,
                Map.of(avecPrix, new PrixReference(q("88"), SourcePrixConvenu.CONTRAT, Optional.empty())));

        // Assert
        assertThat(lignes).extracting(LigneControlee::statut).containsExactly(StatutLigneControlee.EN_ECART, StatutLigneControlee.SANS_PRIX);
    }

    private static final Devise USD = new Devise("USD");
    private static final TauxApplique USD_CAD = new TauxApplique(USD, Devise.CAD, JOUR.minusDays(3), q("1.3456"));

    private static FactureFournisseur.Entete enteteUsd() {
        ControlePrixFabrique.Destination destination = ControlePrixFabrique.Destination.nouvelle();
        return new FactureFournisseur.Entete(new FactureFournisseur.Emission(new NumeroFacture("F-US-0001"), JOUR), destination.fournisseur(),
                "Importateur (fictif)", destination.site(), new CommandeRattachee(UUID.randomUUID(), "C-2026-0009"), USD);
    }

    @Test
    void doitConvertirChaqueLigneAuCentPuisAdditionnerLesLignesConverties() {
        // Arrange
        TauxApplique taux = new TauxApplique(USD, Devise.CAD, JOUR, q("1.5"));
        FactureFournisseur facture = ControlePrixFabrique.facture(LOCATAIRE, enteteUsd(), List.of(
                ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "1", "0.01"),
                ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "1", "0.01")), taux);

        // Act
        BigDecimal tenue = facture.montantTenue();

        // Assert
        // 0,01 × 1,5 = 0,015 → 0,02 par ligne, soit 0,04 (le total d'origine converti, 0,02 × 1,5, donnerait 0,03)
        assertThat(facture.montant()).isEqualByComparingTo("0.02");
        assertThat(tenue).isEqualByComparingTo("0.04").hasScaleOf(2);
        assertThat(facture.taux()).isEqualTo(taux);
    }

    @Test
    void doitControlerLePrixFactureConvertiDansLaDeviseDeTenue() {
        // Arrange
        DenreeId denree = ControlePrixFabrique.denree();
        FactureFournisseur facture = ControlePrixFabrique.facture(LOCATAIRE, enteteUsd(), List.of(ControlePrixFabrique.ligne(denree, "2", "10")),
                USD_CAD);
        ReceptionConstatee reception = new ReceptionConstatee(true, Optional.of(JOUR), Map.of(denree, q("2")));

        // Act
        List<LigneControlee> lignes = facture.controler(new ControlePrix(ToleranceEcart.AUCUNE), reception,
                Map.of(denree, new PrixReference(q("13.4560"), SourcePrixConvenu.CONTRAT, Optional.empty())));

        // Assert
        // 10 USD × 1,3456 = 13,4560 CAD, égal au prix convenu
        assertThat(lignes).singleElement().satisfies(ligne -> {
            assertThat(ligne.statut()).isEqualTo(StatutLigneControlee.CONFORME);
            assertThat(ligne.ligne().prix()).isEqualByComparingTo("13.4560");
        });
    }

    @Test
    void doitRefuserUnTauxDUneAutreDeviseQueLaFacture() {
        // Arrange
        FactureFournisseur.Entete entete = entete();

        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> ControlePrixFabrique.facture(LOCATAIRE, entete,
                List.of(ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "1", "1")), USD_CAD));
    }
}
