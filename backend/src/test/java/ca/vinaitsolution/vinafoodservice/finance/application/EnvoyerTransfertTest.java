package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.EnvoyerTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ReferencesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.StocksTransfert;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ValorisationTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.service.VerificationEnvoi;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ObjetFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.SiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertCreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Itineraire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BancFinance;
import ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Envoi d'un transfert intersite : vérification, valorisation, seuil d'approbation et expédition (VF-23, EF-54, ADR 0134). */
class EnvoyerTransfertTest {

    private final BancFinance banc = new BancFinance();
    private SiteFinanceVue camp;
    private SiteFinanceVue cafeteria;
    private ObjetFinanceVue farine;
    private ObjetFinanceVue saute;
    private UUID transfertDenrees;
    private UUID productionCentralisee;

    @BeforeEach
    void preparer() {
        camp = banc.sources.site("CAMP", true);
        cafeteria = banc.sources.site("CAF", true);
        farine = banc.sources.denree("Farine tout usage", true);
        saute = banc.sources.mets("Sauté", true);
        transfertDenrees = banc.sources.designer(ReferencesFinance.ROLE_TYPES_CHARGE, "TRANSFERT_DENREES", true).id();
        productionCentralisee = banc.sources.designer(ReferencesFinance.ROLE_TYPES_CHARGE, "PRODUCTION_CENTRALISEE", true).id();
        banc.sources.stocker(camp.id(), farine.id(), "25", "1.80");
        banc.sources.chiffrer(saute.id(), "0.79", false);
    }

    @Test
    void doitExpedierAuCoutMoyenPondereUnEnvoiDeDenreesSansSeuil() {
        // Arrange
        EnvoyerTransfertCommande commande = commande("DENREES", ligne(farine.id(), "5"));

        // Act
        TransfertCreeVue cree = banc.envoyer().traiter(commande);

        // Assert
        assertThat(cree.numero()).isEqualTo("T-2026-0001");
        assertThat(cree.etat()).isEqualTo("EN_TRANSIT");
        assertThat(banc.sources.sorties()).singleElement().satisfies(sortie -> {
            assertThat(sortie.site().valeur()).isEqualTo(camp.id());
            assertThat(sortie.transfert().valeur()).isEqualTo(cree.id());
            assertThat(sortie.acte().par()).isEqualTo(CHEF);
            assertThat(sortie.lignes()).containsExactly(new StocksTransfert.LigneStock(farine.id(), q("5"), Optional.empty(), List.of()));
        });
        TransfertIntersite envoye = banc.registres.charger(banc.locataire, new TransfertId(cree.id())).orElseThrow();
        assertThat(envoye.valeur()).isEqualByComparingTo("9.00");
        assertThat(envoye.suivi().expedieLe()).contains(FinanceFabrique.LE);
        assertThat(envoye.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.rang()).isEqualTo(1);
            assertThat(ligne.objet().nom()).isEqualTo("Farine tout usage");
            assertThat(ligne.objet().uniteId()).isEqualTo(farine.uniteId());
        });
    }

    @Test
    void doitSoumettreALApprobationSansToucherAuStockUnEnvoiAuDelaDuSeuil() {
        // Arrange
        ParametresFinance parametres = ParametresFinance.parDefaut(banc.locataire);
        parametres.remplacer(FinanceFabrique.seuil("5"), FinanceFabrique.modification(0, CHEF));
        banc.registres.enregistrer(parametres, VersionAgregat.INITIALE);

        // Act
        TransfertCreeVue cree = banc.envoyer().traiter(commande("DENREES", ligne(farine.id(), "5")));

        // Assert
        assertThat(cree.etat()).isEqualTo("A_APPROUVER");
        assertThat(banc.sources.sorties()).isEmpty();
        assertThat(banc.registres.charger(banc.locataire, new TransfertId(cree.id()))).get()
                .satisfies(transfert -> assertThat(transfert.suivi().expedieLe()).isEmpty());
    }

    @Test
    void doitValoriserLaProductionCentraliseeAuCoutDeRevientSansMouvementDInventaire() {
        // Arrange
        EnvoyerTransfertCommande commande = commande("PRODUCTION_CENTRALISEE", productionCentralisee, ligne(saute.id(), "300"));

        // Act
        TransfertCreeVue cree = banc.envoyer().traiter(commande);

        // Assert
        assertThat(cree.etat()).isEqualTo("EN_TRANSIT");
        assertThat(banc.sources.sorties()).isEmpty();
        TransfertIntersite envoye = banc.registres.charger(banc.locataire, new TransfertId(cree.id())).orElseThrow();
        assertThat(envoye.entete().nature()).isEqualTo(NatureTransfert.PRODUCTION_CENTRALISEE);
        assertThat(envoye.valeur()).isEqualByComparingTo("237.00");
        assertThat(envoye.suivi().expedieLe()).isPresent();
        assertThat(envoye.lignes().getFirst().objet().uniteId()).isEmpty();
    }

    @Test
    void doitRefuserUnMetsAuCoutPartielOuInconnu() {
        // Arrange
        ObjetFinanceVue pouletCreme = banc.sources.mets("Poulet à la crème", true);
        ObjetFinanceVue pouding = banc.sources.mets("Pouding", true);
        banc.sources.chiffrer(pouletCreme.id(), "2.10", true);
        EnvoyerTransfertCommande commande = commande("PRODUCTION_CENTRALISEE", productionCentralisee, ligne(saute.id(), "10"),
                ligne(pouletCreme.id(), "10"), ligne(pouding.id(), "10"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.envoyer().traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(
                        new ErreurChamp("lignes[1].objetId", ValorisationTransferts.COUT_INDISPONIBLE),
                        new ErreurChamp("lignes[2].objetId", ValorisationTransferts.COUT_INDISPONIBLE));
    }

    @Test
    void doitRefuserUnEnvoiAuDelaDuStockDeLEmetteur() {
        // Arrange
        ObjetFinanceVue lait = banc.sources.denree("Lait 2 %", true);
        EnvoyerTransfertCommande commande = commande("DENREES", ligne(farine.id(), "25.001"), ligne(lait.id(), "1"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.envoyer().traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(
                        new ErreurChamp("lignes[0].quantite", ValorisationTransferts.STOCK_INSUFFISANT),
                        new ErreurChamp("lignes[1].quantite", ValorisationTransferts.STOCK_INSUFFISANT));
    }

    @Test
    void doitNommerChaqueChampManquantDeLEnTete() {
        // Arrange
        EnvoyerTransfertCommande commande = new EnvoyerTransfertCommande(banc.locataire, new EnvoyerTransfertCommande.Entete(
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()), List.of(), CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.envoyer().traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(
                        new ErreurChamp("siteEmetteurId", VerificationEnvoi.SITE_INVALIDE),
                        new ErreurChamp("siteBeneficiaireId", VerificationEnvoi.SITE_INVALIDE),
                        new ErreurChamp("nature", NatureTransfert.NATURE_INVALIDE),
                        new ErreurChamp("typeChargeId", VerificationEnvoi.TYPE_CHARGE_INVALIDE));
    }

    @Test
    void doitRefuserUnBeneficiaireInactifUnTypeHorsVigueurEtDesLignesVides() {
        // Arrange
        SiteFinanceVue ferme = banc.sources.site("FERME", false);
        UUID retire = banc.sources.designer(ReferencesFinance.ROLE_TYPES_CHARGE, "RETIRE", false).id();
        EnvoyerTransfertCommande commande = new EnvoyerTransfertCommande(banc.locataire, new EnvoyerTransfertCommande.Entete(
                Optional.of("DENREES"), Optional.of(camp.id()), Optional.of(ferme.id()), Optional.of(retire)), List.of(), CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.envoyer().traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(
                        new ErreurChamp("siteBeneficiaireId", VerificationEnvoi.SITE_INVALIDE),
                        new ErreurChamp("typeChargeId", VerificationEnvoi.TYPE_CHARGE_INVALIDE),
                        new ErreurChamp("lignes", TransfertIntersite.LIGNES_INVALIDES));
    }

    @Test
    void doitRefuserUnTransfertVersLeSiteEmetteur() {
        // Arrange
        EnvoyerTransfertCommande commande = new EnvoyerTransfertCommande(banc.locataire, new EnvoyerTransfertCommande.Entete(
                Optional.of("DENREES"), Optional.of(camp.id()), Optional.of(camp.id()), Optional.of(transfertDenrees)),
                List.of(ligne(farine.id(), "1")), CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.envoyer().traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("siteBeneficiaireId", Itineraire.MEME_SITE));
    }

    @Test
    void doitRefuserPlusDeCentLignes() {
        // Arrange
        List<EnvoyerTransfertCommande.Ligne> lignes = IntStream.rangeClosed(0, TransfertIntersite.LIGNES_MAX)
                .mapToObj(rang -> ligne(UUID.randomUUID(), "1")).toList();
        EnvoyerTransfertCommande commande = new EnvoyerTransfertCommande(banc.locataire, entete("DENREES", transfertDenrees), lignes, CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.envoyer().traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("lignes", TransfertIntersite.LIGNES_INVALIDES));
    }

    @Test
    void doitNommerLesLignesDontLObjetOuLaQuantiteEstInvalide() {
        // Arrange
        ObjetFinanceVue retiree = banc.sources.denree("Farine retirée", false);
        EnvoyerTransfertCommande commande = commande("DENREES", ligne(farine.id(), "1"), ligne(farine.id(), "1"), ligne(retiree.id(), "1"),
                ligne(saute.id(), "0"), new EnvoyerTransfertCommande.Ligne(Optional.of(UUID.randomUUID()), Optional.empty()),
                new EnvoyerTransfertCommande.Ligne(Optional.empty(), Optional.of(q("1.0001"))));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.envoyer().traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(
                        new ErreurChamp("lignes[1].objetId", VerificationEnvoi.OBJET_INVALIDE),
                        new ErreurChamp("lignes[2].objetId", VerificationEnvoi.OBJET_INVALIDE),
                        new ErreurChamp("lignes[3].objetId", VerificationEnvoi.OBJET_INVALIDE),
                        new ErreurChamp("lignes[3].quantite", VerificationEnvoi.QUANTITE_INVALIDE),
                        new ErreurChamp("lignes[4].objetId", VerificationEnvoi.OBJET_INVALIDE),
                        new ErreurChamp("lignes[4].quantite", VerificationEnvoi.QUANTITE_INVALIDE),
                        new ErreurChamp("lignes[5].objetId", VerificationEnvoi.OBJET_INVALIDE),
                        new ErreurChamp("lignes[5].quantite", VerificationEnvoi.QUANTITE_INVALIDE));
    }

    @Test
    void doitRefuserDesLignesSansAucunObjet() {
        // Arrange
        EnvoyerTransfertCommande commande = commande("DENREES",
                new EnvoyerTransfertCommande.Ligne(Optional.empty(), Optional.of(q("1"))));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.envoyer().traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("lignes[0].objetId", VerificationEnvoi.OBJET_INVALIDE));
    }

    @Test
    void doitTaireUnEmetteurHorsDeLaPortee() {
        // Arrange
        banc.restreindre(PermissionFinance.TRANSFERER.code(), cafeteria.id());
        EnvoyerTransfertCommande horsPortee = commande("DENREES", ligne(farine.id(), "1"));

        // Act & Assert
        assertThatExceptionOfType(SiteIntrouvable.class).isThrownBy(() -> banc.envoyer().traiter(horsPortee));
    }

    @Test
    void doitTaireUnEmetteurInconnu() {
        // Arrange
        EnvoyerTransfertCommande inconnu = new EnvoyerTransfertCommande(banc.locataire, new EnvoyerTransfertCommande.Entete(
                Optional.of("DENREES"), Optional.of(UUID.randomUUID()), Optional.of(camp.id()), Optional.of(transfertDenrees)),
                List.of(ligne(farine.id(), "1")), CHEF);

        // Act & Assert
        assertThatExceptionOfType(SiteIntrouvable.class).isThrownBy(() -> banc.envoyer().traiter(inconnu));
    }

    @Test
    void doitNumeroterLesEnvoisSuccessifs() {
        // Arrange
        banc.envoyer().traiter(commande("DENREES", ligne(farine.id(), "1")));

        // Act
        TransfertCreeVue second = banc.envoyer().traiter(commande("DENREES", ligne(farine.id(), "1")));

        // Assert
        assertThat(second.numero()).isEqualTo("T-2026-0002");
        assertThat(Collections.frequency(banc.sources.sorties().stream().map(sortie -> sortie.site().valeur()).toList(), camp.id()))
                .isEqualTo(2);
    }

    private EnvoyerTransfertCommande commande(String nature, EnvoyerTransfertCommande.Ligne... lignes) {
        return commande(nature, transfertDenrees, lignes);
    }

    private EnvoyerTransfertCommande commande(String nature, UUID type, EnvoyerTransfertCommande.Ligne... lignes) {
        return new EnvoyerTransfertCommande(banc.locataire, entete(nature, type), List.of(lignes), CHEF);
    }

    private EnvoyerTransfertCommande.Entete entete(String nature, UUID type) {
        return new EnvoyerTransfertCommande.Entete(Optional.of(nature), Optional.of(camp.id()), Optional.of(cafeteria.id()), Optional.of(type));
    }

    private static EnvoyerTransfertCommande.Ligne ligne(UUID objet, String quantite) {
        return new EnvoyerTransfertCommande.Ligne(Optional.of(objet), Optional.of(new BigDecimal(quantite)));
    }
}
