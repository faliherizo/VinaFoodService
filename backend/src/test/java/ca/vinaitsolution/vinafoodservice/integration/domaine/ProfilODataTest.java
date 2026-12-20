package ca.vinaitsolution.vinafoodservice.integration.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ProfilOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CollectionsAbsentes;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChampOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CollectionOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NomOData;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** VF-47 (ADR 0175) : profil OData du connecteur comptable — noms validés, profil complet, sans doublon, versionné. */
class ProfilODataTest {

    @ParameterizedTest
    @ValueSource(strings = {"Budgets", "_x", "A", "ZBudgets_CDS_2"})
    void doitAdmettreUnIdentifiantODataSimple(String nom) {
        // Act
        NomOData lu = new NomOData(nom);

        // Assert
        assertThat(lu.valeur()).isEqualTo(lu.toString()).isEqualTo(nom);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "1Budgets", "Budgets?$top=1", "a.b", "a/b", "a b", "a'b", "Bé"})
    void doitRefuserUnNomQuiNEstPasUnIdentifiantOData(String nom) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomOData(nom))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("nom", NomOData.INVALIDE));
    }

    @Test
    void doitBornerLeNomA128Caracteres() {
        // Arrange
        String limite = "A".repeat(128);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomOData(limite + "A"));
    }

    @Test
    void doitReprendreLesHypothesesDeVf27ParDefaut() {
        // Act
        ProfilOData profil = ProfilOData.parDefaut(EchangesFabrique.locataire());

        // Assert
        ProfilOData.Contenu contenu = profil.contenu();
        assertThat(List.of(contenu.collection(CollectionOData.BUDGETS), contenu.collection(CollectionOData.FACTURES),
                contenu.collection(CollectionOData.LIGNES_FACTURE), contenu.collection(CollectionOData.PAIEMENTS),
                contenu.collection(CollectionOData.ENGAGEMENTS), contenu.collection(CollectionOData.DEMANDES), contenu.champ(ChampOData.DOCUMENT),
                contenu.filtreIncremental())).extracting(NomOData::valeur).containsExactly("Budgets", "SupplierInvoices", "Items",
                "SupplierPayments", "Commitments", "CreditChargeRequests", "Document", "LastChangeDateTime");
        assertThat(contenu.envoiSecret()).isEqualTo(EnvoiSecret.BASIC);
        assertThat(profil.revision().version().numero()).isZero();
        assertThat(contenu.champs()).hasSize(ChampOData.values().length);
    }

    @Test
    void doitRendreDesNomsQuiNeChangentPlus() {
        // Arrange
        Map<CollectionOData, NomOData> collections = new EnumMap<>(ProfilOData.Contenu.PAR_DEFAUT.collections());
        ProfilOData.Contenu contenu = new ProfilOData.Contenu(collections, ProfilOData.Contenu.PAR_DEFAUT.champs(),
                new NomOData("ChangedOn"), EnvoiSecret.CORPS);

        // Act
        collections.put(CollectionOData.BUDGETS, new NomOData("Autre"));

        // Assert
        assertThat(contenu.collection(CollectionOData.BUDGETS).valeur()).isEqualTo("Budgets");
    }

    @Test
    void doitExigerUnNomPourChaqueCollectionEtChaqueChamp() {
        // Arrange
        Map<CollectionOData, NomOData> collections = new EnumMap<>(ProfilOData.Contenu.PAR_DEFAUT.collections());
        collections.remove(CollectionOData.PAIEMENTS);
        Map<ChampOData, NomOData> champs = ProfilOData.Contenu.PAR_DEFAUT.champs();
        NomOData filtre = new NomOData("ChangedOn");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ProfilOData.Contenu(collections, champs, filtre,
                EnvoiSecret.BASIC)).extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("collections.PAIEMENTS", NomOData.INVALIDE));
    }

    @Test
    void doitRefuserDeuxChampsDUneMemeCollectionSousLeMemeNom() {
        // Arrange
        Map<ChampOData, NomOData> champs = new EnumMap<>(ProfilOData.Contenu.PAR_DEFAUT.champs());
        champs.put(ChampOData.EXERCICE, new NomOData("CostCenter"));
        Map<CollectionOData, NomOData> collections = ProfilOData.Contenu.PAR_DEFAUT.collections();
        NomOData filtre = new NomOData("ChangedOn");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ProfilOData.Contenu(collections, champs, filtre,
                EnvoiSecret.BASIC)).extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("champs.EXERCICE", ProfilOData.CHAMP_EN_DOUBLE));
    }

    @Test
    void doitAdmettreLeMemeNomDansDeuxCollectionsDistinctes() {
        // Arrange
        Map<ChampOData, NomOData> champs = new EnumMap<>(ProfilOData.Contenu.PAR_DEFAUT.champs());
        champs.put(ChampOData.EXERCICE, new NomOData("Material"));

        // Act
        ProfilOData.Contenu contenu = new ProfilOData.Contenu(ProfilOData.Contenu.PAR_DEFAUT.collections(), champs,
                new NomOData("ChangedOn"), EnvoiSecret.BASIC);

        // Assert
        assertThat(contenu.champ(ChampOData.EXERCICE).valeur()).isEqualTo("Material");
    }

    @Test
    void doitSituerChaqueChampDansSesCollections() {
        // Act
        List<Boolean> figure = List.of(ChampOData.ARTICLE.figureDans(CollectionOData.LIGNES_FACTURE),
                ChampOData.ARTICLE.figureDans(CollectionOData.FACTURES), ChampOData.REFERENCE.figureDans(CollectionOData.DEMANDES));

        // Assert
        assertThat(figure).containsExactly(true, false, true);
    }

    @Test
    void doitVersionnerLeRemplacement() {
        // Arrange
        ProfilOData profil = ProfilOData.parDefaut(EchangesFabrique.locataire());

        // Act
        ProfilOData remplace = profil.remplacer(ProfilOData.Contenu.PAR_DEFAUT, EchangesFabrique.modification(0));

        // Assert
        assertThat(remplace.revision().version().numero()).isEqualTo(1);
        assertThat(remplace.revision().auteur()).contains(EchangesFabrique.AUTEUR);
        assertThat(remplace.locataire()).isEqualTo(profil.locataire());
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionDepassee() {
        // Arrange
        ProfilOData profil = ProfilOData.parDefaut(EchangesFabrique.locataire());

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> profil.remplacer(ProfilOData.Contenu.PAR_DEFAUT,
                EchangesFabrique.modification(4)));
    }

    @Test
    void doitNommerLesCollectionsAbsentesSansPartagerLaListe() {
        // Arrange
        List<String> absentes = new ArrayList<>(List.of("Budgets"));
        CollectionsAbsentes echec = new CollectionsAbsentes(absentes);

        // Act
        absentes.add("Commitments");

        // Assert
        assertThat(echec.absentes()).containsExactly("Budgets");
        assertThat(echec.code()).isEqualTo("integration.profil.collections-absentes");
    }
}
