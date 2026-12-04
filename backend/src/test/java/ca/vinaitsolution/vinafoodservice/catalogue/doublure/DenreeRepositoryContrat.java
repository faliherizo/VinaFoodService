package ca.vinaitsolution.vinafoodservice.catalogue.doublure;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.ArticleFournisseur;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.ArticleDejaReference;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.CodeDenreeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.DenreeIntrouvable;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.port.DenreeRepository;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.BaseNutritive;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CategorieId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FacteurConversion;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Nutriment;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.SourceValeurs;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ValeursNutritives;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat du port d'écriture des denrées, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface DenreeRepositoryContrat {

    DenreeRepository denrees();

    /** Denrée complète enregistrée : allergènes, valeurs par portion, conversion et deux articles, enregistrée à la version 5 en une mise à jour. */
    static Denree complete(DenreeRepository depot, LocataireId locataire, String code) {
        Denree denree = CatalogueFabrique.denree(locataire, code);
        depot.ajouter(denree);
        Denree fichee = denree.modifier(CatalogueFabrique.fiche(code, "Lait 2 %", new CategorieId(UUID.randomUUID()),
                Map.of(CatalogueFabrique.allergene(), PresenceAllergene.CONTIENT, CatalogueFabrique.allergene(), PresenceAllergene.TRACES)),
                CatalogueFabrique.surVersion(denree));
        Denree nourrie = fichee.definirValeursNutritives(new ValeursNutritives(BaseNutritive.PORTION,
                Optional.of(new Quantite(new BigDecimal("250"), CatalogueFabrique.unite())),
                Map.of(Nutriment.ENERGIE, new BigDecimal("130"), Nutriment.SODIUM, new BigDecimal("120.5")),
                Optional.of(new SourceValeurs("Étiquette du fournisseur"))), CatalogueFabrique.surVersion(fichee));
        Denree convertie = nourrie.definirConversions(Map.of(CatalogueFabrique.unite(), new FacteurConversion(new BigDecimal("0.001"))),
                CatalogueFabrique.surVersion(nourrie));
        Denree garnie = CatalogueFabrique.avecArticles(convertie, 2);
        depot.mettreAJour(garnie, VersionAgregat.INITIALE);
        return garnie;
    }

    @Test
    default void doitRelireUneDenreeCompleteDansSonTenant() {
        // Arrange
        Denree denree = complete(denrees(), new LocataireId(UUID.randomUUID()), "LAI-0002");

        // Act
        Optional<Denree> relue = denrees().charger(denree.locataire(), denree.id());

        // Assert
        assertThat(relue).get().usingRecursiveComparison().isEqualTo(denree);
    }

    @Test
    default void doitNeRienRelireDepuisUnAutreTenant() {
        // Arrange
        Denree denree = CatalogueFabrique.denree(new LocataireId(UUID.randomUUID()), "PRO-0001");
        denrees().ajouter(denree);

        // Act
        Optional<Denree> relue = denrees().charger(new LocataireId(UUID.randomUUID()), denree.id());

        // Assert
        assertThat(relue).isEmpty();
    }

    @Test
    default void doitRefuserUneMiseAJourPartieDUneVersionDepassee() {
        // Arrange
        Denree denree = CatalogueFabrique.denree(new LocataireId(UUID.randomUUID()), "PRO-0001");
        denrees().ajouter(denree);
        Denree premiere = denree.retirer(CatalogueFabrique.surVersion(denree));
        denrees().mettreAJour(premiere, VersionAgregat.INITIALE);
        Denree concurrente = denree.modifier(denree.contenu().fiche(), CatalogueFabrique.surVersion(denree));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> denrees().mettreAJour(concurrente, VersionAgregat.INITIALE));
    }

    @Test
    default void doitRefuserLaMiseAJourDUneDenreeAbsente() {
        // Arrange
        Denree absente = CatalogueFabrique.denree(new LocataireId(UUID.randomUUID()), "PRO-0001");

        // Act & Assert
        assertThatExceptionOfType(DenreeIntrouvable.class).isThrownBy(() -> denrees().mettreAJour(absente, VersionAgregat.INITIALE));
    }

    @Test
    default void doitRefuserUnCodeDejaUtiliseDansLeTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        denrees().ajouter(CatalogueFabrique.denree(locataire, "PRO-0001"));
        Denree doublon = CatalogueFabrique.denree(locataire, "PRO-0001");

        // Act & Assert
        assertThatExceptionOfType(CodeDenreeDejaUtilise.class).isThrownBy(() -> denrees().ajouter(doublon));
    }

    @Test
    default void doitAdmettreLeMemeCodeDansUnAutreTenant() {
        // Arrange
        denrees().ajouter(CatalogueFabrique.denree(new LocataireId(UUID.randomUUID()), "PRO-0001"));
        Denree ailleurs = CatalogueFabrique.denree(new LocataireId(UUID.randomUUID()), "PRO-0001");

        // Act
        denrees().ajouter(ailleurs);

        // Assert
        assertThat(denrees().charger(ailleurs.locataire(), ailleurs.id())).isPresent();
    }

    @Test
    default void doitRefuserDeRenommerUneDenreeAvecUnCodeDejaUtilise() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        denrees().ajouter(CatalogueFabrique.denree(locataire, "PRO-0001"));
        Denree autre = CatalogueFabrique.denree(locataire, "PRO-0002");
        denrees().ajouter(autre);
        Denree renommee = autre.modifier(CatalogueFabrique.fiche("PRO-0001", "Poulet", autre.contenu().fiche().categorie(), Map.of()),
                CatalogueFabrique.surVersion(autre));

        // Act & Assert
        assertThatExceptionOfType(CodeDenreeDejaUtilise.class).isThrownBy(() -> denrees().mettreAJour(renommee, VersionAgregat.INITIALE));
    }

    @Test
    default void doitRefuserUnProduitDeFournisseurDejaReferenceParUneAutreDenree() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        FournisseurId fournisseur = CatalogueFabrique.fournisseur();
        Denree premiere = CatalogueFabrique.denree(locataire, "PRO-0001");
        denrees().ajouter(premiere);
        denrees().mettreAJour(premiere.ajouterArticle(CatalogueFabrique.article(fournisseur, "DN-1", "18"),
                CatalogueFabrique.surVersion(premiere)), VersionAgregat.INITIALE);
        Denree seconde = CatalogueFabrique.denree(locataire, "PRO-0002");
        denrees().ajouter(seconde);
        Denree enDouble = seconde.ajouterArticle(CatalogueFabrique.article(fournisseur, "DN-1", "4"), CatalogueFabrique.surVersion(seconde));

        // Act & Assert
        assertThatExceptionOfType(ArticleDejaReference.class).isThrownBy(() -> denrees().mettreAJour(enDouble, VersionAgregat.INITIALE));
    }

    @Test
    default void doitAdmettreLeProduitDUnArticleRetireSurUneAutreDenree() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        FournisseurId fournisseur = CatalogueFabrique.fournisseur();
        ArticleFournisseur ancien = CatalogueFabrique.article(fournisseur, "DN-1", "18");
        Denree premiere = CatalogueFabrique.denree(locataire, "PRO-0001");
        denrees().ajouter(premiere);
        Denree avecArticle = premiere.ajouterArticle(ancien, CatalogueFabrique.surVersion(premiere));
        denrees().mettreAJour(avecArticle, VersionAgregat.INITIALE);
        denrees().mettreAJour(avecArticle.retirerArticle(ancien.id(), CatalogueFabrique.surVersion(avecArticle)), new VersionAgregat(1));
        Denree seconde = CatalogueFabrique.denree(locataire, "PRO-0002");
        denrees().ajouter(seconde);
        Denree reprise = seconde.ajouterArticle(CatalogueFabrique.article(fournisseur, "DN-1", "4"), CatalogueFabrique.surVersion(seconde));

        // Act
        denrees().mettreAJour(reprise, VersionAgregat.INITIALE);

        // Assert
        assertThat(denrees().charger(locataire, seconde.id())).get().extracting(d -> d.contenu().articles().size()).isEqualTo(1);
    }
}
