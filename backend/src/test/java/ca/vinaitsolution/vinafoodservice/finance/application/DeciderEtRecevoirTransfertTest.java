package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.DeciderTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.EnvoyerTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RecevoirTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ReferencesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.StocksTransfert;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ObjetFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.SiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransfertIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BancFinance;
import ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.CONSEILLER;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.GERANT;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Approbation, refus et réception d'un transfert : séparation des tâches, verrou du site touché, charge interne (VF-23, EF-54). */
class DeciderEtRecevoirTransfertTest {

    private final BancFinance banc = new BancFinance();
    private SiteFinanceVue camp;
    private SiteFinanceVue cafeteria;
    private ObjetFinanceVue farine;
    private ObjetFinanceVue lait;
    private ObjetFinanceVue saute;
    private UUID typeDenrees;

    @BeforeEach
    void preparer() {
        camp = banc.sources.site("CAMP", true);
        cafeteria = banc.sources.site("CAF", true);
        farine = banc.sources.denree("Farine tout usage", true);
        lait = banc.sources.denree("Lait 2 %", true);
        saute = banc.sources.mets("Sauté", true);
        typeDenrees = banc.sources.designer(ReferencesFinance.ROLE_TYPES_CHARGE, "TRANSFERT_DENREES", true).id();
        banc.sources.stocker(camp.id(), farine.id(), "25", "1.80");
        banc.sources.stocker(camp.id(), lait.id(), "40", "1.50");
        banc.sources.chiffrer(saute.id(), "0.79", false);
    }

    @Test
    void doitExpedierLeTransfertApprouveParUneAutrePersonne() {
        // Arrange
        UUID transfert = aApprouver("DENREES", farine.id());

        // Act
        VersionEnregistreeVue version = banc.decider().traiter(decision(transfert, DeciderTransfertCommande.Decision.approbation(), CONSEILLER));

        // Assert
        assertThat(version.version()).isEqualTo(1);
        assertThat(etat(transfert)).isEqualTo("EN_TRANSIT");
        assertThat(banc.sources.sorties()).singleElement().satisfies(sortie -> assertThat(sortie.acte().par()).isEqualTo(CONSEILLER));
        assertThat(banc.registres.charger(banc.locataire, new TransfertId(transfert))).get()
                .satisfies(approuve -> assertThat(approuve.suivi().expedieLe()).isPresent());
    }

    @Test
    void doitValoriserAuCoutDeRevientLaProductionCentraliseeApprouvee() {
        // Arrange
        UUID transfert = aApprouver("PRODUCTION_CENTRALISEE", saute.id());
        banc.sources.chiffrer(saute.id(), "0.80", false);

        // Act
        banc.decider().traiter(decision(transfert, DeciderTransfertCommande.Decision.approbation(), CONSEILLER));

        // Assert
        assertThat(banc.sources.sorties()).isEmpty();
        assertThat(banc.registres.charger(banc.locataire, new TransfertId(transfert))).get()
                .satisfies(approuve -> assertThat(approuve.valeur()).isEqualByComparingTo("8.00"));
    }

    @Test
    void doitRefuserLeTransfertAvecLeMotifSaisi() {
        // Arrange
        UUID transfert = aApprouver("DENREES", farine.id());

        // Act
        banc.decider().traiter(decision(transfert, DeciderTransfertCommande.Decision.refus(Optional.of("Budget atteint")), CONSEILLER));

        // Assert
        assertThat(etat(transfert)).isEqualTo("REFUSE");
        assertThat(banc.sources.sorties()).isEmpty();
        assertThat(banc.registres.charger(banc.locataire, new TransfertId(transfert))).get()
                .satisfies(refuse -> assertThat(refuse.suivi().decision().motifRefus()).contains(new Motif("Budget atteint")));
    }

    @Test
    void doitExigerLeMotifDUnRefus() {
        // Arrange
        UUID transfert = aApprouver("DENREES", farine.id());
        DeciderTransfertCommande commande = decision(transfert, DeciderTransfertCommande.Decision.refus(Optional.empty()), CONSEILLER);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.decider().traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("motif", Motif.MOTIF_INVALIDE));
    }

    @Test
    void doitTaireUnTransfertDontLEmetteurEstHorsDeLaPorteeDApprobation() {
        // Arrange
        UUID transfert = aApprouver("DENREES", farine.id());
        banc.restreindre(PermissionFinance.APPROUVER.code(), cafeteria.id());
        DeciderTransfertCommande commande = decision(transfert, DeciderTransfertCommande.Decision.approbation(), CONSEILLER);

        // Act & Assert
        assertThatExceptionOfType(TransfertIntrouvable.class).isThrownBy(() -> banc.decider().traiter(commande));
    }

    @Test
    void doitTaireUnTransfertInconnu() {
        // Arrange
        DeciderTransfertCommande inconnu = decision(UUID.randomUUID(), DeciderTransfertCommande.Decision.approbation(), CONSEILLER);

        // Act & Assert
        assertThatExceptionOfType(TransfertIntrouvable.class).isThrownBy(() -> banc.decider().traiter(inconnu));
    }

    @Test
    void doitEntrerAuCoutDExpeditionLesSeulesQuantitesRecuesEtImputerLaCharge() {
        // Arrange
        UUID transfert = enTransit(ligne(farine.id(), "5"), ligne(lait.id(), "2"));

        // Act
        VersionEnregistreeVue version = banc.recevoir().traiter(reception(transfert, List.of(Optional.of(q("4")), Optional.of(q("0"))),
                Optional.of("Sac percé, lait oublié")));

        // Assert
        assertThat(version.version()).isEqualTo(1);
        assertThat(banc.sources.entrees()).singleElement().satisfies(entree -> {
            assertThat(entree.site().valeur()).isEqualTo(cafeteria.id());
            assertThat(entree.acte().par()).isEqualTo(GERANT);
            assertThat(entree.lignes()).containsExactly(new StocksTransfert.LigneStock(farine.id(), q("4"), Optional.of(q("1.80")), List.of()));
        });
        TransfertDetailVue detail = banc.registres.transfert(banc.locataire, new TransfertId(transfert)).orElseThrow();
        assertThat(detail.transfert().description().etat()).isEqualTo("RECU");
        assertThat(detail.charge()).hasValueSatisfying(charge -> assertThat(charge.montant()).isEqualByComparingTo("7.20"));
    }

    @Test
    void doitNeRienEntrerQuandRienNEstRecu() {
        // Arrange
        UUID transfert = enTransit(ligne(farine.id(), "5"));

        // Act
        banc.recevoir().traiter(reception(transfert, List.of(Optional.of(q("0"))), Optional.of("Livraison perdue")));

        // Assert
        assertThat(banc.sources.entrees()).isEmpty();
        assertThat(banc.registres.transfert(banc.locataire, new TransfertId(transfert))).get()
                .satisfies(detail -> assertThat(detail.charge()).hasValueSatisfying(charge -> assertThat(charge.montant()).isZero()));
    }

    @Test
    void doitRecevoirUneProductionCentraliseeSansMouvementDInventaire() {
        // Arrange
        UUID transfert = banc.envoyer().traiter(new EnvoyerTransfertCommande(banc.locataire, entete("PRODUCTION_CENTRALISEE"),
                List.of(ligne(saute.id(), "100")), CHEF)).id();

        // Act
        banc.recevoir().traiter(reception(transfert, List.of(Optional.of(q("100"))), Optional.of("  ")));

        // Assert
        assertThat(banc.sources.entrees()).isEmpty();
        assertThat(etat(transfert)).isEqualTo("RECU");
    }

    @Test
    void doitNommerLaQuantiteRecueManquanteEtLeMotifInvalide() {
        // Arrange
        UUID transfert = enTransit(ligne(farine.id(), "5"));
        RecevoirTransfertCommande commande = reception(transfert, List.of(Optional.empty()), Optional.of("x".repeat(Motif.LONGUEUR_MAX + 1)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.recevoir().traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(
                        new ErreurChamp("lignes[0].quantiteRecue", TransfertIntersite.QUANTITE_RECUE_INVALIDE),
                        new ErreurChamp("motif", Motif.MOTIF_INVALIDE));
    }

    @Test
    void doitTaireLaReceptionAUnePersonneHorsDuSiteBeneficiaire() {
        // Arrange
        UUID transfert = enTransit(ligne(farine.id(), "5"));
        banc.restreindre(PermissionFinance.TRANSFERER.code(), camp.id());
        RecevoirTransfertCommande commande = reception(transfert, List.of(Optional.of(q("5"))), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(TransfertIntrouvable.class).isThrownBy(() -> banc.recevoir().traiter(commande));
    }

    private UUID aApprouver(String nature, UUID objet) {
        ParametresFinance parametres = ParametresFinance.parDefaut(banc.locataire);
        parametres.remplacer(FinanceFabrique.seuil("1"), FinanceFabrique.modification(0, CHEF));
        banc.registres.enregistrer(parametres, VersionAgregat.INITIALE);
        return banc.envoyer().traiter(new EnvoyerTransfertCommande(banc.locataire, entete(nature), List.of(ligne(objet, "10")), CHEF)).id();
    }

    private UUID enTransit(EnvoyerTransfertCommande.Ligne... lignes) {
        return banc.envoyer().traiter(new EnvoyerTransfertCommande(banc.locataire, entete("DENREES"), List.of(lignes), CHEF)).id();
    }

    private EnvoyerTransfertCommande.Entete entete(String nature) {
        return new EnvoyerTransfertCommande.Entete(Optional.of(nature), Optional.of(camp.id()), Optional.of(cafeteria.id()),
                Optional.of(typeDenrees));
    }

    private DeciderTransfertCommande decision(UUID transfert, DeciderTransfertCommande.Decision decision, Acteur auteur) {
        return new DeciderTransfertCommande(banc.locataire, new TransfertId(transfert), decision, VersionAgregat.INITIALE, auteur);
    }

    private RecevoirTransfertCommande reception(UUID transfert, List<Optional<BigDecimal>> recues, Optional<String> motif) {
        return new RecevoirTransfertCommande(banc.locataire, new TransfertId(transfert), new RecevoirTransfertCommande.Reception(recues, motif),
                VersionAgregat.INITIALE, GERANT);
    }

    private String etat(UUID transfert) {
        return banc.registres.transfert(banc.locataire, new TransfertId(transfert)).orElseThrow().transfert().description().etat();
    }

    private static EnvoyerTransfertCommande.Ligne ligne(UUID objet, String quantite) {
        return new EnvoyerTransfertCommande.Ligne(Optional.of(objet), Optional.of(new BigDecimal(quantite)));
    }
}
