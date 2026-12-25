package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.ReponseFournisseurDonnee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.CommandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ControleHorsPortee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ControleTropVaste;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.EmissionParLAuteur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.FactureIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.LigneDejaDemandee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.NumeroFactureDejaSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransitionDemandeInvalide;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DecisionFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FiltreFactures;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReceptionConstatee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseDemandes;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilDoubleControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ToleranceEcart;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.ACHETEUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.modification;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Valeurs, paramètres, périmètres et exceptions du contrôle des prix facturés (VF-21, EF-43). */
class ValeursControlePrixTest {

    @Test
    void doitLireUneSemaineIsoEtEnDonnerLesBornes() {
        // Act
        SemaineIso semaine = SemaineIso.lire(" 2026-W53 ");

        // Assert
        assertThat(semaine.du()).isEqualTo(LocalDate.of(2026, 12, 28));
        assertThat(semaine.au()).isEqualTo(LocalDate.of(2027, 1, 3));
        assertThat(semaine).hasToString("2026-W53");
        assertThat(SemaineIso.de(LocalDate.of(2027, 1, 1))).isEqualTo(semaine);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"2026-49", "2026-W5", "1999-W10", "2101-W01", "2026-W00", "2025-W53"})
    void doitRefuserUneSemaineInvalide(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> SemaineIso.lire(texte))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("semaine", SemaineIso.INVALIDE));
    }

    @Test
    void doitArrondirLesTolerancesAuCentieme() {
        // Act
        ToleranceEcart tolerance = new ToleranceEcart(q("1.5"), q("100000"));

        // Assert
        assertThat(tolerance.pourcentage()).isEqualTo(q("1.50"));
        assertThat(tolerance.montant()).isEqualTo(q("100000.00"));
    }

    @Test
    void doitNommerChaqueToleranceInvalide() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ToleranceEcart(q("100.01"), q("-1")))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(
                        new ErreurChamp("tolerancePourcentage", ToleranceEcart.INVALIDE),
                        new ErreurChamp("toleranceMontant", ToleranceEcart.INVALIDE));
    }

    @Test
    void doitRefuserUneToleranceManquanteOuAuDelaDe100000Dollars() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ToleranceEcart(null, q("100000.01")))
                .extracting(ValidationEchouee::erreurs).asList().hasSize(2);
    }

    @Test
    void doitRefuserUneToleranceAuMillieme() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ToleranceEcart(q("1.001"), q("1")))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("tolerancePourcentage", ToleranceEcart.INVALIDE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "10000000.01", "1.001"})
    void doitRefuserUnSeuilDeDoubleControleInvalide(String montant) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new SeuilDoubleControle(Optional.of(q(montant))))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("seuilDoubleControle", SeuilDoubleControle.INVALIDE));
    }

    @Test
    void doitDireSiUnMontantDepasseLeSeuil() {
        // Arrange
        SeuilDoubleControle seuil = new SeuilDoubleControle(Optional.of(q("1000")));

        // Act
        boolean depasse = seuil.estDepassePar(q("1000.01"));

        // Assert
        assertThat(depasse).isTrue();
        assertThat(seuil.estDepassePar(q("1000"))).isFalse();
        assertThat(SeuilDoubleControle.AUCUN.estDepassePar(q("1000000"))).isFalse();
    }

    @Test
    void doitNettoyerUnNumeroDeFacture() {
        // Act
        NumeroFacture numero = new NumeroFacture("  F-77812/A ");

        // Assert
        assertThat(numero.valeur()).isEqualTo("F-77812/A");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "-F1", "F<1>", "F12345678901234567890123456789012345678901"})
    void doitRefuserUnNumeroDeFactureInvalide(String invalide) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NumeroFacture(invalide))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("numero", NumeroFacture.INVALIDE));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"cad", "CA", "CADX"})
    void doitRefuserUneDeviseInvalide(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Devise(code))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("devise", Devise.INVALIDE));
    }

    @Test
    void doitBornerLaQuantiteEtLePrixDUneLigneFacturee() {
        // Act
        boolean quantite = LigneFacture.estQuantiteValide(q("99999.000"));

        // Assert
        assertThat(quantite).isTrue();
        assertThat(LigneFacture.estQuantiteValide(null)).isFalse();
        assertThat(LigneFacture.estQuantiteValide(q("0"))).isFalse();
        assertThat(LigneFacture.estQuantiteValide(q("99999.001"))).isFalse();
        assertThat(LigneFacture.estQuantiteValide(q("1.0001"))).isFalse();
        assertThat(LigneFacture.estPrixValide(q("1000000"))).isTrue();
        assertThat(LigneFacture.estPrixValide(null)).isFalse();
        assertThat(LigneFacture.estPrixValide(q("-1"))).isFalse();
        assertThat(LigneFacture.estPrixValide(q("1000000.0001"))).isFalse();
        assertThat(LigneFacture.estPrixValide(q("1.00001"))).isFalse();
    }

    @Test
    void doitArrondirLeMontantDUneLigneAuCent() {
        // Arrange
        LigneFacture ligne = ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "1.333", "1.0001");

        // Act
        java.math.BigDecimal montant = ligne.montant();

        // Assert
        assertThat(montant).isEqualTo(q("1.33"));
    }

    @Test
    void doitNettoyerUnMotif() {
        // Act
        Justification motif = new Justification("  Prix révisé ");

        // Assert
        assertThat(motif.valeur()).isEqualTo("Prix révisé");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "x"})
    void doitExigerUnMotifDe1A500Caracteres(String invalide) {
        // Arrange
        String motif = "x".equals(invalide) ? invalide.repeat(Justification.LONGUEUR_MAX + 1) : invalide;

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Justification(motif))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("motif", Justification.INVALIDE));
    }

    @Test
    void doitNumeroterParNatureEtDeduireLaNatureDuSensDeLEcart() {
        // Act
        NumeroAjustement numero = NumeroAjustement.de(NatureAjustement.CREDIT, 2026, 42);

        // Assert
        assertThat(numero.valeur()).isEqualTo("CR-2026-0042");
        assertThat(NatureAjustement.de(q("0.00"))).isEmpty();
        assertThat(NatureAjustement.de(q("0.01"))).contains(NatureAjustement.CREDIT);
        assertThat(NatureAjustement.de(q("-0.01"))).contains(NatureAjustement.CHARGE);
        assertThat(NatureAjustement.CHARGE.prefixe()).isEqualTo("CH");
    }

    @Test
    void doitCouvrirSelonLePerimetreDeLUtilisateur() {
        // Arrange
        FournisseurId fournisseur = new FournisseurId(UUID.randomUUID());
        SiteId site = new SiteId(UUID.randomUUID());
        FournisseurId autreFournisseur = new FournisseurId(UUID.randomUUID());
        SiteId autreSite = new SiteId(UUID.randomUUID());

        // Act
        PerimetreControle tenant = new PerimetreControle.ToutLeTenant();

        // Assert
        assertThat(tenant.nature()).isEqualTo(PerimetreControle.Nature.TENANT);
        assertThat(tenant.couvre(autreFournisseur, autreSite)).isTrue();
        PerimetreControle sien = new PerimetreControle.DuFournisseur(fournisseur);
        assertThat(sien.nature()).isEqualTo(PerimetreControle.Nature.FOURNISSEUR);
        assertThat(sien.couvre(fournisseur, autreSite)).isTrue();
        assertThat(sien.couvre(autreFournisseur, site)).isFalse();
        PerimetreControle sites = new PerimetreControle.DesSites(new HashSet<>(Set.of(site)));
        assertThat(sites.nature()).isEqualTo(PerimetreControle.Nature.SITES);
        assertThat(sites.couvre(autreFournisseur, site)).isTrue();
        assertThat(sites.couvre(fournisseur, autreSite)).isFalse();
    }

    @Test
    void doitRefuserUnPerimetreDeSitesVide() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PerimetreControle.DesSites(Set.of()));
    }

    @Test
    void doitBornerLeFiltreDesFacturesEtFigerSesSites() {
        // Arrange
        Set<SiteId> sites = new HashSet<>(Set.of(new SiteId(UUID.randomUUID())));

        // Act
        FiltreFactures filtre = new FiltreFactures(new SemaineIso(2026, 49), Optional.empty(), Optional.of(sites), 1);

        // Assert
        sites.add(new SiteId(UUID.randomUUID()));
        assertThat(filtre.sites()).get().satisfies(figes -> assertThat(figes).hasSize(1));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new FiltreFactures(new SemaineIso(2026, 49), Optional.empty(), Optional.empty(), 0));
    }

    @Test
    void doitTenirPourNulleLaQuantiteRecueDUneDenreeNonConstatee() {
        // Arrange
        DenreeId constatee = ControlePrixFabrique.denree();
        ReceptionConstatee reception = new ReceptionConstatee(true, Optional.empty(), Map.of(constatee, q("2")));

        // Act
        java.math.BigDecimal absente = reception.recue(ControlePrixFabrique.denree());

        // Assert
        assertThat(absente).isZero();
        assertThat(reception.recue(constatee)).isEqualByComparingTo("2");
    }

    @Test
    void doitRemplacerLesParametresSurLaVersionLue() {
        // Arrange
        ParametresControle parametres = ParametresControle.parDefaut(new LocataireId(UUID.randomUUID()));
        ToleranceEcart tolerance = new ToleranceEcart(q("1"), q("5"));
        SeuilDoubleControle seuil = new SeuilDoubleControle(Optional.of(q("1000")));
        ParametresControle.Reglages reglages = new ParametresControle.Reglages(tolerance, seuil, ReponseDemandes.ACHETEUR);

        // Act
        parametres.remplacer(reglages, modification(0, ACHETEUR));

        // Assert
        assertThat(parametres.tolerance()).isEqualTo(tolerance);
        assertThat(parametres.seuil()).isEqualTo(seuil);
        assertThat(parametres.reponseDemandes()).isEqualTo(ReponseDemandes.ACHETEUR);
        assertThat(parametres.revision().version().numero()).isEqualTo(1);
        assertThat(parametres.locataire()).isNotNull();
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> parametres.remplacer(reglages, modification(0, ACHETEUR)));
    }

    @Test
    void doitCoderChaquePermissionEtChaqueException() {
        // Act
        List<ExceptionMetier> exceptions = List.of(new CommandeIntrouvable(), new ControleHorsPortee(), new ControleTropVaste(),
                new DemandeIntrouvable(), new EmissionParLAuteur(), new FactureIntrouvable(), new LigneDejaDemandee(),
                new NumeroFactureDejaSaisi(), new TransitionDemandeInvalide());

        // Assert
        assertThat(exceptions).extracting(ExceptionMetier::code).containsExactly("finance.commande.introuvable",
                "finance.controle.hors-portee", "finance.controle.trop-de-factures", "finance.demande.introuvable",
                "finance.demande.emission-par-l-auteur", "finance.facture.introuvable", "finance.demande.ligne-deja-demandee",
                "finance.facture.numero-deja-saisi", "finance.demande.transition-invalide");
        assertThat(PermissionControlePrix.values()).extracting(PermissionControlePrix::code)
                .containsExactly("finance.controle.lire", "finance.controle.saisir", "finance.controle.emettre", "finance.controle.repondre");
    }

    @Test
    void doitExigerChaqueComposanteDUneDecisionEtDUnEcartDeReponse() {
        // Arrange
        Instant le = Instant.parse("2026-11-26T15:00:00Z");
        UUID site = UUID.randomUUID();
        List<ThrowingCallable> donnees = List.of(
                () -> new DecisionFournisseur(true, null, Optional.empty()),
                () -> new DecisionFournisseur(false, Optional.empty(), null),
                () -> new ReponseFournisseurDonnee.Ecart(null, true, BigDecimal.ONE, "CAD", le),
                () -> new ReponseFournisseurDonnee.Ecart(site, true, null, "CAD", le),
                () -> new ReponseFournisseurDonnee.Ecart(site, true, BigDecimal.ONE, null, le),
                () -> new ReponseFournisseurDonnee.Ecart(site, true, BigDecimal.ONE, "CAD", null));

        // Act
        List<Throwable> refus = donnees.stream().map(Assertions::catchThrowable).toList();

        // Assert
        assertThat(refus).hasSize(6).allMatch(NullPointerException.class::isInstance);
    }
}
