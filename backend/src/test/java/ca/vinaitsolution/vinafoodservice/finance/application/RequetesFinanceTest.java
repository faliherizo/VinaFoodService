package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.EnvoyerTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RemplacerParametresFinanceCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ReferencesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireParametresFinanceRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireTransfertRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerMetsFinanceRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerTransfertsRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.RechercherDenreesFinanceRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ReferencesFinanceRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.RechercherDenreesFinanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.service.VerificationEnvoi;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ObjetFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferencesFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.SiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilApprobation;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BancFinance;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Lectures et paramètres du module finance : portée d'organisation, référentiels désignés, recherche bornée (VF-23, EF-54). */
class RequetesFinanceTest {

    private final BancFinance banc = new BancFinance();
    private final Pagination premiere = new Pagination(1, 20);
    private SiteFinanceVue camp;
    private SiteFinanceVue cafeteria;
    private ObjetFinanceVue farine;
    private UUID transfert;

    @BeforeEach
    void preparer() {
        camp = banc.sources.site("CAMP", true);
        cafeteria = banc.sources.site("CAF", true);
        farine = banc.sources.denree("Farine tout usage", true);
        UUID type = banc.sources.designer(ReferencesFinance.ROLE_TYPES_CHARGE, "TRANSFERT_DENREES", true).id();
        banc.sources.stocker(camp.id(), farine.id(), "25", "1.80");
        transfert = banc.envoyer().traiter(new EnvoyerTransfertCommande(banc.locataire, new EnvoyerTransfertCommande.Entete(
                Optional.of("DENREES"), Optional.of(camp.id()), Optional.of(cafeteria.id()), Optional.of(type)),
                List.of(new EnvoyerTransfertCommande.Ligne(Optional.of(farine.id()), Optional.of(q("5")))), CHEF)).id();
    }

    @Test
    void doitListerLesTransfertsRecusDUnSiteLisible() {
        // Arrange
        banc.restreindre(PermissionFinance.LIRE.code(), cafeteria.id());

        // Act
        Page<TransfertVue> recus = banc.lister().traiter(new ListerTransfertsRequete(banc.locataire, Optional.of(cafeteria.id()),
                Optional.of("RECUS"), premiere));

        // Assert
        assertThat(recus.elements()).extracting(TransfertVue::id).containsExactly(transfert);
        assertThat(banc.lister().traiter(new ListerTransfertsRequete(banc.locataire, Optional.of(cafeteria.id()), Optional.empty(), premiere))
                .total()).isZero();
    }

    @Test
    void doitExigerLeSite() {
        // Arrange
        ListerTransfertsRequete sansSite = new ListerTransfertsRequete(banc.locataire, Optional.empty(), Optional.empty(), premiere);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.lister().traiter(sansSite))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("siteId", VerificationEnvoi.SITE_INVALIDE));
    }

    @Test
    void doitExigerUnSensConnu() {
        // Arrange
        ListerTransfertsRequete sensInconnu = new ListerTransfertsRequete(banc.locataire, Optional.of(camp.id()), Optional.of("TOUS"), premiere);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.lister().traiter(sensInconnu))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("sens", CriteresTransferts.SENS_INVALIDE));
    }

    @Test
    void doitTaireUnSiteHorsDeLaPortee() {
        // Arrange
        banc.restreindre(PermissionFinance.LIRE.code(), cafeteria.id());
        ListerTransfertsRequete horsPortee = new ListerTransfertsRequete(banc.locataire, Optional.of(camp.id()), Optional.empty(), premiere);

        // Act & Assert
        assertThatExceptionOfType(SiteIntrouvable.class).isThrownBy(() -> banc.lister().traiter(horsPortee));
    }

    @Test
    void doitTaireUnSiteInconnu() {
        // Arrange
        ListerTransfertsRequete inconnu = new ListerTransfertsRequete(banc.locataire, Optional.of(UUID.randomUUID()), Optional.empty(), premiere);

        // Act & Assert
        assertThatExceptionOfType(SiteIntrouvable.class).isThrownBy(() -> banc.lister().traiter(inconnu));
    }

    @Test
    void doitLireUnTransfertDepuisLUnOuLAutreDeSesSites() {
        // Arrange
        banc.restreindre(PermissionFinance.LIRE.code(), cafeteria.id());
        LireTransfertRequete requete = new LireTransfertRequete(banc.locataire, new TransfertId(transfert));

        // Act
        boolean lisibleDuBeneficiaire = banc.lire().traiter(requete).isPresent();

        // Assert
        assertThat(lisibleDuBeneficiaire).isTrue();
        banc.restreindre(PermissionFinance.LIRE.code(), camp.id());
        assertThat(banc.lire().traiter(requete)).isPresent();
        banc.restreindre(PermissionFinance.LIRE.code(), UUID.randomUUID());
        assertThat(banc.lire().traiter(requete)).isEmpty();
    }

    @Test
    void doitNommerLesCataloguesManquantsEtLesSitesSelonLaPortee() {
        // Arrange
        banc.restreindre(PermissionFinance.TRANSFERER.code(), camp.id());

        // Act
        ReferencesFinanceVue references = banc.references().traiter(new ReferencesFinanceRequete(banc.locataire));

        // Assert
        assertThat(references.typesCharge()).extracting(valeur -> valeur.code()).containsExactly("TRANSFERT_DENREES");
        assertThat(references.unites()).isEmpty();
        assertThat(references.cataloguesManquants()).containsExactly(ReferencesFinance.ROLE_UNITES);
        assertThat(references.sites().tous()).extracting(SiteFinanceVue::id).containsExactly(camp.id(), cafeteria.id());
        assertThat(references.sites().lisibles()).containsExactly(camp.id(), cafeteria.id());
        assertThat(references.sites().emetteurs()).containsExactly(camp.id());
        assertThat(references.seuilApprobation()).isEmpty();
    }

    @Test
    void doitRendreLeSeuilDuTenantDansLesReferences() {
        // Arrange
        banc.sources.designer(ReferencesFinance.ROLE_UNITES, "KG", true);
        banc.remplacerParametres().traiter(new RemplacerParametresFinanceCommande(banc.locataire, VersionAgregat.INITIALE,
                new RemplacerParametresFinanceCommande.Reglages(Optional.of(q("500")), Optional.empty()), CHEF));

        // Act
        ReferencesFinanceVue references = banc.references().traiter(new ReferencesFinanceRequete(banc.locataire));

        // Assert
        assertThat(references.seuilApprobation()).contains(q("500"));
        assertThat(references.cataloguesManquants()).isEmpty();
    }

    @Test
    void doitRendreLesParametresParDefautPuisRemplacesALaVersionLue() {
        // Arrange
        ParametresFinanceVue parDefaut = banc.lireParametres().traiter(new LireParametresFinanceRequete(banc.locataire)).orElseThrow();

        // Act
        VersionEnregistreeVue version = banc.remplacerParametres().traiter(new RemplacerParametresFinanceCommande(banc.locataire,
                VersionAgregat.INITIALE, new RemplacerParametresFinanceCommande.Reglages(Optional.of(q("750.50")), Optional.empty()), CHEF));

        // Assert
        assertThat(parDefaut).isEqualTo(new ParametresFinanceVue(Optional.empty(), "CAD", 0));
        assertThat(version.version()).isEqualTo(1);
        assertThat(banc.lireParametres().traiter(new LireParametresFinanceRequete(banc.locataire))).get()
                .satisfies(vue -> assertThat(vue.seuilApprobation()).contains(q("750.50")));
    }

    @Test
    void doitRefuserUnSeuilInvalide() {
        // Arrange
        RemplacerParametresFinanceCommande negatif = new RemplacerParametresFinanceCommande(banc.locataire, VersionAgregat.INITIALE,
                new RemplacerParametresFinanceCommande.Reglages(Optional.of(q("-1")), Optional.empty()), CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.remplacerParametres().traiter(negatif))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("seuilApprobation", SeuilApprobation.SEUIL_INVALIDE));
    }

    @Test
    void doitRefuserDesParametresSurUneVersionPerimee() {
        // Arrange
        RemplacerParametresFinanceCommande perimee = new RemplacerParametresFinanceCommande(banc.locataire, new VersionAgregat(4),
                new RemplacerParametresFinanceCommande.Reglages(Optional.empty(), Optional.empty()), CHEF);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> banc.remplacerParametres().traiter(perimee));
    }

    @Test
    void doitChercherLesDenreesActivesSurUnTexteRetranche() {
        // Arrange
        banc.sources.denree("Farine retirée", false);

        // Act
        List<ObjetFinanceVue> trouvees = banc.rechercher().traiter(new RechercherDenreesFinanceRequete(banc.locataire, Optional.of("  fari ")));

        // Assert
        assertThat(trouvees).extracting(ObjetFinanceVue::id).containsExactly(farine.id());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"f", "   f  "})
    void doitRefuserUnTexteDeRechercheTropCourt(String texte) {
        // Arrange
        RechercherDenreesFinanceRequete requete = new RechercherDenreesFinanceRequete(banc.locataire, Optional.ofNullable(texte));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.rechercher().traiter(requete))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("texte", RechercherDenreesFinanceGestionnaire.TEXTE_INVALIDE));
    }

    @Test
    void doitRefuserUnTexteDeRechercheTropLong() {
        // Arrange
        RechercherDenreesFinanceRequete requete = new RechercherDenreesFinanceRequete(banc.locataire, Optional.of("x".repeat(101)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.rechercher().traiter(requete));
    }

    @Test
    void doitPaginerLesMetsActifs() {
        // Arrange
        banc.sources.mets("Sauté", true);
        banc.sources.mets("Pouding", true);
        banc.sources.mets("Crêpes retirées", false);

        // Act
        Page<ObjetFinanceVue> page = banc.listerMets().traiter(new ListerMetsFinanceRequete(banc.locataire, new Pagination(1, 1)));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(ObjetFinanceVue::nom).containsExactly("Sauté");
        assertThat(page.elements().getFirst().uniteId()).isEmpty();
    }
}
