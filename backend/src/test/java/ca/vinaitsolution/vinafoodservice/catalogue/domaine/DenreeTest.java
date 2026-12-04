package ca.vinaitsolution.vinafoodservice.catalogue.domaine;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.ArticleFournisseur;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.ArticleDejaReference;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.ArticleIntrouvable;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.DenreeRetiree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.PlafondArticlesAtteint;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.BaseNutritive;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CategorieId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FacteurConversion;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Nutriment;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ValeursNutritives;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.CatalogueFabrique;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Agrégat denrée (VF-02, EF-29, EF-30) : fiche, valeurs nutritives, conversions, articles, retrait, verrou optimiste. */
class DenreeTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UniteId kilogramme = CatalogueFabrique.unite();
    private final Denree poulet = CatalogueFabrique.denree(locataire, "PRO-0001", kilogramme);

    @Test
    void doitCreerUneDenreeActiveEtVideALaVersionInitiale() {
        // Act
        Denree.Contenu contenu = poulet.contenu();

        // Assert
        assertThat(contenu).extracting(Denree.Contenu::estActive, Denree.Contenu::valeursNutritives, Denree.Contenu::conversions,
                Denree.Contenu::articles).containsExactly(true, Optional.empty(), Map.of(), List.of());
    }

    @Test
    void doitModifierLaFicheEtPasserALaVersionSuivante() {
        // Arrange
        Denree.Fiche fiche = CatalogueFabrique.fiche("pro-0009", "Poulet entier", new CategorieId(UUID.randomUUID()),
                Map.of(CatalogueFabrique.allergene(), PresenceAllergene.TRACES));

        // Act
        Denree modifiee = poulet.modifier(fiche, CatalogueFabrique.surVersion(poulet));

        // Assert
        assertThat(modifiee).extracting(d -> d.contenu().fiche(), d -> d.revision().version(), Denree::id, Denree::locataire)
                .containsExactly(fiche, new VersionAgregat(1), poulet.id(), locataire);
    }

    @Test
    void doitRefuserUneModificationPrepareeSurUneVersionDepassee() {
        // Arrange
        Denree.Fiche fiche = poulet.contenu().fiche();

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> poulet.modifier(fiche, CatalogueFabrique.surVersion(3)));
    }

    @Test
    void doitRefuserToutChangementDUneDenreeRetiree() {
        // Arrange
        Denree retiree = poulet.retirer(CatalogueFabrique.surVersion(poulet));

        // Act & Assert
        assertThatExceptionOfType(DenreeRetiree.class)
                .isThrownBy(() -> retiree.modifier(retiree.contenu().fiche(), CatalogueFabrique.surVersion(retiree)));
    }

    @Test
    void doitConserverLaDenreeRetireeLisible() {
        // Act
        Denree retiree = poulet.retirer(CatalogueFabrique.surVersion(poulet));

        // Assert
        assertThat(retiree.contenu()).extracting(Denree.Contenu::estActive, Denree.Contenu::fiche)
                .containsExactly(false, poulet.contenu().fiche());
    }

    @Test
    void doitDefinirLesValeursNutritives() {
        // Arrange
        ValeursNutritives valeurs = new ValeursNutritives(BaseNutritive.CENT_GRAMMES, Optional.empty(),
                Map.of(Nutriment.ENERGIE, new BigDecimal("120")), Optional.empty());

        // Act
        Denree definie = poulet.definirValeursNutritives(valeurs, CatalogueFabrique.surVersion(poulet));

        // Assert
        assertThat(definie.contenu().valeursNutritives()).contains(valeurs);
    }

    @Test
    void doitDefinirLesConversionsVersLUnitePrincipale() {
        // Arrange
        Map<UniteId, FacteurConversion> conversions = Map.of(CatalogueFabrique.unite(), new FacteurConversion(new BigDecimal("0.001")));

        // Act
        Denree definie = poulet.definirConversions(conversions, CatalogueFabrique.surVersion(poulet));

        // Assert
        assertThat(definie.contenu().conversions()).isEqualTo(conversions);
    }

    @Test
    void doitRefuserDeConvertirLUnitePrincipaleEnElleMeme() {
        // Arrange
        Map<UniteId, FacteurConversion> conversions = Map.of(kilogramme, new FacteurConversion(BigDecimal.ONE));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> poulet.definirConversions(conversions, CatalogueFabrique.surVersion(poulet)))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("conversions", Denree.CONVERSION_UNITE_PRINCIPALE));
    }

    @Test
    void doitRefuserPlusDeVingtConversions() {
        // Arrange
        Map<UniteId, FacteurConversion> conversions = CatalogueFabrique.conversions(Denree.CONVERSIONS_MAX + 1);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> poulet.definirConversions(conversions, CatalogueFabrique.surVersion(poulet)))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("conversions", Denree.CONVERSIONS_TROP_NOMBREUSES));
    }

    @Test
    void doitAjouterUnArticleApresLesAutres() {
        // Arrange
        FournisseurId fournisseur = CatalogueFabrique.fournisseur();
        ArticleFournisseur premier = CatalogueFabrique.article(fournisseur, "DN-1", "18");
        ArticleFournisseur second = CatalogueFabrique.article(fournisseur, "DN-2", "4.5");
        Denree avecUn = poulet.ajouterArticle(premier, CatalogueFabrique.surVersion(poulet));

        // Act
        Denree avecDeux = avecUn.ajouterArticle(second, CatalogueFabrique.surVersion(avecUn));

        // Assert
        assertThat(avecDeux.contenu().articles()).containsExactly(premier, second);
    }

    @Test
    void doitRefuserUnArticleDesignantUnProduitDejaReference() {
        // Arrange
        FournisseurId fournisseur = CatalogueFabrique.fournisseur();
        Denree avecUn = poulet.ajouterArticle(CatalogueFabrique.article(fournisseur, "DN-1", "18"), CatalogueFabrique.surVersion(poulet));
        ArticleFournisseur doublon = CatalogueFabrique.article(fournisseur, "DN-1", "9");

        // Act & Assert
        assertThatExceptionOfType(ArticleDejaReference.class)
                .isThrownBy(() -> avecUn.ajouterArticle(doublon, CatalogueFabrique.surVersion(avecUn)));
    }

    @Test
    void doitAdmettreDeNouveauLeProduitDUnArticleRetire() {
        // Arrange
        FournisseurId fournisseur = CatalogueFabrique.fournisseur();
        ArticleFournisseur ancien = CatalogueFabrique.article(fournisseur, "DN-1", "18");
        Denree avecUn = poulet.ajouterArticle(ancien, CatalogueFabrique.surVersion(poulet));
        Denree sansActif = avecUn.retirerArticle(ancien.id(), CatalogueFabrique.surVersion(avecUn));

        // Act
        Denree rajoute = sansActif.ajouterArticle(CatalogueFabrique.article(fournisseur, "DN-1", "9"), CatalogueFabrique.surVersion(sansActif));

        // Assert
        assertThat(rajoute.contenu().articles()).extracting(ArticleFournisseur::estActif).containsExactly(false, true);
    }

    @Test
    void doitRefuserUnArticleAuDelaDuPlafond() {
        // Arrange
        Denree complete = CatalogueFabrique.avecArticles(poulet, Denree.ARTICLES_MAX);
        ArticleFournisseur deTrop = CatalogueFabrique.article(CatalogueFabrique.fournisseur(), "DN-X", "1");

        // Act & Assert
        assertThatExceptionOfType(PlafondArticlesAtteint.class)
                .isThrownBy(() -> complete.ajouterArticle(deTrop, CatalogueFabrique.surVersion(complete)));
    }

    @Test
    void doitRetirerUnSeulArticleEtGarderLesAutresActifs() {
        // Arrange
        ArticleFournisseur premier = CatalogueFabrique.article(CatalogueFabrique.fournisseur(), "DN-1", "18");
        ArticleFournisseur second = CatalogueFabrique.article(CatalogueFabrique.fournisseur(), "DN-2", "18");
        Denree avecUn = poulet.ajouterArticle(premier, CatalogueFabrique.surVersion(poulet));
        Denree avecDeux = avecUn.ajouterArticle(second, CatalogueFabrique.surVersion(avecUn));

        // Act
        Denree apres = avecDeux.retirerArticle(premier.id(), CatalogueFabrique.surVersion(avecDeux));

        // Assert
        assertThat(apres.contenu().articles()).containsExactly(premier.retire(), second);
    }

    @Test
    void doitRefuserDeRetirerUnArticleAbsentDeLaDenree() {
        // Arrange
        ArticleId inconnu = new ArticleId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ArticleIntrouvable.class)
                .isThrownBy(() -> poulet.retirerArticle(inconnu, CatalogueFabrique.surVersion(poulet)));
    }

    @Test
    void doitDistinguerLesArticlesQuiNeDesignentPasLeMemeProduit() {
        // Arrange
        FournisseurId fournisseur = CatalogueFabrique.fournisseur();
        ArticleFournisseur reference = CatalogueFabrique.article(fournisseur, "DN-1", "18");
        ArticleFournisseur autreFournisseur = CatalogueFabrique.article(CatalogueFabrique.fournisseur(), "DN-1", "18");
        ArticleFournisseur autreCode = CatalogueFabrique.article(fournisseur, "DN-2", "18");

        // Act
        List<Boolean> memes = List.of(reference.designeLeMemeProduitQue(reference.retire()),
                reference.retire().designeLeMemeProduitQue(reference), reference.designeLeMemeProduitQue(autreFournisseur),
                reference.designeLeMemeProduitQue(autreCode), reference.designeLeMemeProduitQue(reference));

        // Assert
        assertThat(memes).containsExactly(false, false, false, false, true);
    }
}
