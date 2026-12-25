package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.DemandeAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeChargeEmise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeCreditEmise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.ReponseFournisseurDonnee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.EmissionParLAuteur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransitionDemandeInvalide;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CanalRepondant;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DecisionFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilDoubleControle;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.ACHETEUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.JOUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.LE;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.VERIFICATRICE;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.ajustement;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.modification;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Machine à états d'une demande de crédit ou de charge et double contrôle de son émission (VF-21, EF-43 ; ADR 0148). */
class DemandeAjustementTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final FactureFournisseur FACTURE = ControlePrixFabrique.facture(LOCATAIRE, ControlePrixFabrique.entete("F-2026-0001", JOUR,
            ControlePrixFabrique.Destination.nouvelle()), List.of(ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "3", "92")));
    private static final SeuilDoubleControle SEUIL_10 = new SeuilDoubleControle(Optional.of(q("10")));

    private static final DecisionFournisseur ACCEPTEE = new DecisionFournisseur(true, Optional.empty(), Optional.empty());

    private static DecisionFournisseur refus(String motif) {
        return new DecisionFournisseur(false, Optional.empty(), Optional.of(new Justification(motif)));
    }

    private static DecisionFournisseur partielle(String montant) {
        return new DecisionFournisseur(true, Optional.of(new BigDecimal(montant)), Optional.empty());
    }

    private static DemandeAjustement credit() {
        return ControlePrixFabrique.demande(LOCATAIRE, FACTURE, 1, List.of(ajustement(ControlePrixFabrique.denree(), "12.00")));
    }

    private static DemandeAjustement emise() {
        DemandeAjustement demande = credit();
        demande.emettre(modification(0, VERIFICATRICE), SEUIL_10);
        return demande;
    }

    @Test
    void doitPreparerUnBrouillonNumeroteDontLaNatureSuitLeSensDesEcarts() {
        // Act
        DemandeAjustement demande = ControlePrixFabrique.demande(LOCATAIRE, FACTURE, 7, List.of(ajustement(ControlePrixFabrique.denree(),
                "-4.00"), ajustement(ControlePrixFabrique.denree(), "-1.50")));

        // Assert
        assertThat(demande.entete().nature()).isEqualTo(NatureAjustement.CHARGE);
        assertThat(demande.entete().numero().valeur()).isEqualTo("CH-2026-0007");
        assertThat(demande.etat()).isEqualTo(EtatAjustement.BROUILLON);
        assertThat(demande.montant()).isEqualByComparingTo("5.50");
        assertThat(demande.locataire()).isEqualTo(LOCATAIRE);
        assertThat(demande.contenu().preparation()).isEqualTo(new Acte(ACHETEUR, LE));
        assertThat(demande.revision().version().numero()).isZero();
        assertThat(demande.estEnCours()).isTrue();
    }

    @Test
    void doitRefuserUnePreparationSansLigne() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> DemandeAjustement.natureDe(List.of()))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("denreeIds", DemandeAjustement.LIGNES_INVALIDES));
    }

    @Test
    void doitRefuserUneLigneDontLEcartEstNul() {
        // Arrange
        List<LigneAjustement> lignes = List.of(ajustement(ControlePrixFabrique.denree(), "0.00"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> DemandeAjustement.natureDe(lignes))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("denreeIds", DemandeAjustement.LIGNES_INVALIDES));
    }

    @Test
    void doitRefuserDeMelerCreditEtCharge() {
        // Arrange
        List<LigneAjustement> lignes = List.of(ajustement(ControlePrixFabrique.denree(), "12.00"),
                ajustement(ControlePrixFabrique.denree(), "-3.00"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> DemandeAjustement.natureDe(lignes))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("denreeIds", DemandeAjustement.NATURES_MELANGEES));
    }

    @Test
    void doitEmettreUnCreditEtPublierSonEvenement() {
        // Arrange
        DemandeAjustement demande = credit();

        // Act
        EvenementDomaine evenement = demande.emettre(modification(0, VERIFICATRICE), SEUIL_10);

        // Assert
        assertThat(demande.etat()).isEqualTo(EtatAjustement.EMISE);
        assertThat(demande.suivi().emission()).contains(new Acte(VERIFICATRICE, modification(0, VERIFICATRICE).le()));
        assertThat(evenement).isInstanceOfSatisfying(DemandeCreditEmise.class, emise -> {
            assertThat(emise.locataire()).isEqualTo(LOCATAIRE);
            assertThat(emise.demande()).isEqualTo(demande.id().valeur());
            assertThat(emise.numero()).isEqualTo("CR-2026-0001");
            assertThat(emise.destinataire().fournisseur()).isEqualTo(FACTURE.entete().fournisseur().valeur());
            assertThat(emise.destinataire().site()).isEqualTo(FACTURE.entete().site().valeur());
            assertThat(emise.somme().montant()).isEqualByComparingTo("12.00");
            assertThat(emise.somme().devise()).isEqualTo("CAD");
            assertThat(emise.emiseLe()).isEqualTo(modification(0, VERIFICATRICE).le());
        });
    }

    @Test
    void doitEmettreUneChargeEtPublierSonEvenement() {
        // Arrange
        DemandeAjustement demande = ControlePrixFabrique.demande(LOCATAIRE, FACTURE, 2, List.of(ajustement(ControlePrixFabrique.denree(),
                "-24.00")));

        // Act
        EvenementDomaine evenement = demande.emettre(modification(0, ACHETEUR), SeuilDoubleControle.AUCUN);

        // Assert
        assertThat(evenement).isInstanceOfSatisfying(DemandeChargeEmise.class, emise -> {
            assertThat(emise.numero()).isEqualTo("CH-2026-0002");
            assertThat(emise.somme().montant()).isEqualByComparingTo("24.00");
        });
    }

    @Test
    void doitExigerUneAutrePersonneQueLAuteurAuDelaDuSeuil() {
        // Arrange
        DemandeAjustement demande = credit();

        // Act & Assert
        assertThatExceptionOfType(EmissionParLAuteur.class).isThrownBy(() -> demande.emettre(modification(0, ACHETEUR), SEUIL_10));
    }

    @Test
    void doitLaisserLAuteurEmettreSousLeSeuil() {
        // Arrange
        DemandeAjustement demande = credit();

        // Act
        demande.emettre(modification(0, ACHETEUR), new SeuilDoubleControle(Optional.of(q("12.00"))));

        // Assert
        assertThat(demande.etat()).isEqualTo(EtatAjustement.EMISE);
    }

    @Test
    void doitRefuserUneTransitionSurUneVersionPerimee() {
        // Arrange
        DemandeAjustement demande = credit();

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> demande.emettre(modification(3, VERIFICATRICE), SeuilDoubleControle.AUCUN));
    }

    @Test
    void doitConsignerLAcceptationDuFournisseurSansMotif() {
        // Arrange
        DemandeAjustement demande = emise();

        // Act
        demande.consignerReponse(new DecisionFournisseur(true, Optional.empty(), Optional.of(new Justification("ignoré"))),
                CanalRepondant.CONSIGNEE, modification(1, ACHETEUR));

        // Assert
        assertThat(demande.etat()).isEqualTo(EtatAjustement.ACCEPTEE);
        assertThat(demande.suivi().reponse()).get().satisfies(reponse -> {
            assertThat(reponse.estAcceptee()).isTrue();
            assertThat(reponse.motifRefus()).isEmpty();
            assertThat(reponse.acte().par()).isEqualTo(ACHETEUR);
        });
        assertThat(demande.suivi().emission()).isPresent();
    }

    @Test
    void doitConsignerLeRefusMotiveDuFournisseur() {
        // Arrange
        DemandeAjustement demande = emise();

        // Act
        demande.consignerReponse(refus("Prix révisé au contrat"), CanalRepondant.CONSIGNEE, modification(1, ACHETEUR));

        // Assert
        assertThat(demande.etat()).isEqualTo(EtatAjustement.REFUSEE);
        assertThat(demande.estEnCours()).isFalse();
        assertThat(demande.suivi().reponse()).get().satisfies(reponse ->
                assertThat(reponse.motifRefus()).contains(new Justification("Prix révisé au contrat")));
    }

    @Test
    void doitPublierLaReponseDonneeParLePortailAvecSonCanal() {
        // Arrange
        DemandeAjustement demande = emise();

        // Act
        EvenementDomaine evenement = demande.consignerReponse(refus("Prix déjà crédité"),
                CanalRepondant.PORTAIL_FOURNISSEUR, modification(1, ACHETEUR));

        // Assert
        assertThat(demande.suivi().reponse()).get().extracting(ReponseFournisseur::canal).isEqualTo(CanalRepondant.PORTAIL_FOURNISSEUR);
        assertThat(evenement).isInstanceOfSatisfying(ReponseFournisseurDonnee.class, donnee -> {
            assertThat(donnee.locataire()).isEqualTo(LOCATAIRE);
            assertThat(donnee.demande()).isEqualTo(demande.id().valeur());
            assertThat(donnee.numero()).isEqualTo(demande.entete().numero().valeur());
            assertThat(donnee.canal()).isEqualTo("PORTAIL_FOURNISSEUR");
            assertThat(donnee.le()).isEqualTo(modification(1, ACHETEUR).le());
            assertThat(donnee.estParLePortail()).isTrue();
        });
    }

    @Test
    void doitPublierUneReponseConsigneeQuiNEstPasParLePortail() {
        // Arrange
        DemandeAjustement demande = emise();

        // Act
        EvenementDomaine evenement = demande.consignerReponse(ACCEPTEE, CanalRepondant.CONSIGNEE, modification(1, ACHETEUR));

        // Assert
        assertThat(evenement).isInstanceOfSatisfying(ReponseFournisseurDonnee.class, donnee -> {
            assertThat(donnee.canal()).isEqualTo("CONSIGNEE");
            assertThat(donnee.estParLePortail()).isFalse();
        });
    }

    @Test
    void doitExigerLeMotifDUnRefus() {
        // Arrange
        DemandeAjustement demande = emise();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> demande.consignerReponse(new DecisionFournisseur(false, Optional.empty(), Optional.empty()),
                        CanalRepondant.CONSIGNEE, modification(1, ACHETEUR)))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("motif", Justification.INVALIDE));
    }

    @Test
    void doitPublierLEcartAContrepasserDUnCreditRefuse() {
        // Arrange
        DemandeAjustement demande = emise();

        // Act
        EvenementDomaine evenement = demande.consignerReponse(refus("Prix déjà crédité"), CanalRepondant.CONSIGNEE, modification(1, ACHETEUR));

        // Assert
        assertThat(demande.montantContrepasse()).isEqualByComparingTo("12.00");
        assertThat(evenement).isInstanceOfSatisfying(ReponseFournisseurDonnee.class, donnee -> assertThat(donnee.ecart()).isEqualTo(
                new ReponseFournisseurDonnee.Ecart(demande.entete().origine().site().valeur(), true, new BigDecimal("12.00"), "CAD",
                        modification(0, VERIFICATRICE).le())));
    }

    @Test
    void doitPublierUneChargeRefuseeCommeUneCharge() {
        // Arrange
        DemandeAjustement demande = ControlePrixFabrique.demande(LOCATAIRE, FACTURE, 2, List.of(ajustement(ControlePrixFabrique.denree(),
                "-4.00")));
        demande.emettre(modification(0, VERIFICATRICE), SeuilDoubleControle.AUCUN);

        // Act
        EvenementDomaine evenement = demande.consignerReponse(refus("Livraison conforme"), CanalRepondant.CONSIGNEE, modification(1, ACHETEUR));

        // Assert
        assertThat(evenement).isInstanceOfSatisfying(ReponseFournisseurDonnee.class, donnee -> {
            assertThat(donnee.ecart().estCredit()).isFalse();
            assertThat(donnee.ecart().montant()).isEqualByComparingTo("4.00");
        });
    }

    @Test
    void doitNeContrepasserQueLEcartDUneAcceptationPartielle() {
        // Arrange
        DemandeAjustement demande = emise();

        // Act
        EvenementDomaine evenement = demande.consignerReponse(partielle("7.5"), CanalRepondant.CONSIGNEE, modification(1, ACHETEUR));

        // Assert
        assertThat(demande.etat()).isEqualTo(EtatAjustement.ACCEPTEE);
        assertThat(demande.suivi().reponse()).get().satisfies(reponse -> {
            assertThat(reponse.montantAccepte()).contains(new BigDecimal("7.50"));
            assertThat(reponse.motifRefus()).isEmpty();
        });
        assertThat(demande.montantContrepasse()).isEqualByComparingTo("4.50");
        assertThat(evenement).isInstanceOfSatisfying(ReponseFournisseurDonnee.class, donnee ->
                assertThat(donnee.ecart().montant()).isEqualByComparingTo("4.50"));
    }

    @Test
    void doitTenirPourTotaleUneAcceptationDuMontantDemande() {
        // Arrange
        DemandeAjustement demande = emise();

        // Act
        EvenementDomaine evenement = demande.consignerReponse(partielle("12"), CanalRepondant.CONSIGNEE, modification(1, ACHETEUR));

        // Assert
        assertThat(demande.suivi().reponse()).get().satisfies(reponse -> assertThat(reponse.montantAccepte()).isEmpty());
        assertThat(evenement).isInstanceOfSatisfying(ReponseFournisseurDonnee.class, donnee ->
                assertThat(donnee.ecart().montant()).isZero());
    }

    @Test
    void doitNeRienContrepasserDUneAcceptationTotale() {
        // Arrange
        DemandeAjustement acceptee = emise();
        acceptee.consignerReponse(ACCEPTEE, CanalRepondant.CONSIGNEE, modification(1, ACHETEUR));

        // Act
        BigDecimal contrepasse = acceptee.montantContrepasse();

        // Assert
        assertThat(contrepasse).isEqualByComparingTo("0.00");
    }

    @Test
    void doitNeRienContrepasserSansReponse() {
        // Arrange
        DemandeAjustement emise = emise();

        // Act
        BigDecimal contrepasse = emise.montantContrepasse();

        // Assert
        assertThat(contrepasse).isEqualByComparingTo("0.00");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "12.01", "7.505"})
    void doitRefuserUnMontantAccepteHorsDesBornes(String montant) {
        // Arrange
        DemandeAjustement demande = emise();

        // Act
        Throwable refus = catchThrowable(() -> demande.consignerReponse(partielle(montant), CanalRepondant.CONSIGNEE,
                modification(1, ACHETEUR)));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs())
                .containsExactly(new ErreurChamp("montantAccepte", DemandeAjustement.MONTANT_ACCEPTE_INVALIDE)));
        assertThat(demande.etat()).isEqualTo(EtatAjustement.EMISE);
    }

    @Test
    void doitRefuserUnMontantAccepteJointAUnRefus() {
        // Arrange
        DemandeAjustement demande = emise();
        DecisionFournisseur refusChiffre = new DecisionFournisseur(false, Optional.of(new BigDecimal("5")),
                Optional.of(new Justification("Non")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> demande.consignerReponse(refusChiffre, CanalRepondant.CONSIGNEE, modification(1, ACHETEUR)))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("montantAccepte", DemandeAjustement.MONTANT_ACCEPTE_INVALIDE));
    }

    @Test
    void doitReglerUneDemandeAcceptee() {
        // Arrange
        DemandeAjustement demande = emise();
        demande.consignerReponse(ACCEPTEE, CanalRepondant.CONSIGNEE, modification(1, ACHETEUR));

        // Act
        demande.regler(modification(2, ACHETEUR));

        // Assert
        assertThat(demande.etat()).isEqualTo(EtatAjustement.REGLEE);
        assertThat(demande.suivi().reglement()).contains(new Acte(ACHETEUR, modification(2, ACHETEUR).le()));
        assertThat(demande.suivi().reponse()).isPresent();
        assertThat(demande.revision().version().numero()).isEqualTo(3);
    }

    @Test
    void doitRefuserDeReglerUnBrouillon() {
        // Arrange
        DemandeAjustement brouillon = credit();

        // Act & Assert
        assertThatExceptionOfType(TransitionDemandeInvalide.class).isThrownBy(() -> brouillon.regler(modification(0, ACHETEUR)));
    }

    @Test
    void doitRefuserDeConsignerUneReponseAUnBrouillon() {
        // Arrange
        DemandeAjustement brouillon = credit();

        // Act & Assert
        assertThatExceptionOfType(TransitionDemandeInvalide.class)
                .isThrownBy(() -> brouillon.consignerReponse(ACCEPTEE, CanalRepondant.CONSIGNEE, modification(0, ACHETEUR)));
    }

    @Test
    void doitRefuserDEmettreDeuxFois() {
        // Arrange
        DemandeAjustement emise = emise();

        // Act & Assert
        assertThatExceptionOfType(TransitionDemandeInvalide.class)
                .isThrownBy(() -> emise.emettre(modification(1, VERIFICATRICE), SeuilDoubleControle.AUCUN));
    }
}
