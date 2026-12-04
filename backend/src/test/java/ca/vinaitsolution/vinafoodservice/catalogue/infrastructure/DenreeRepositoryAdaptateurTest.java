package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.ArticleFournisseur;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.port.DenreeRepository;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.CatalogueFabrique;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.DenreeRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du dépôt contre PostgreSQL, et ce que seule la base garantit : un article retiré reste la même ligne (ses prix s'y
 * rattacheront, VF-03) et le rôle applicatif ne peut ni supprimer un article ni changer son fournisseur ou son code produit.
 */
class DenreeRepositoryAdaptateurTest extends IntegrationPostgres implements DenreeRepositoryContrat {

    @Autowired
    private DenreeRepository denrees;

    @Override
    public DenreeRepository denrees() {
        return denrees;
    }

    @Test
    void doitConserverLaLigneDUnArticleRetire() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ArticleFournisseur article = CatalogueFabrique.article(CatalogueFabrique.fournisseur(), "DN-1", "18");
        Denree denree = CatalogueFabrique.denree(locataire, "PRO-0001");
        denrees.ajouter(denree);
        Denree avecArticle = denree.ajouterArticle(article, CatalogueFabrique.surVersion(denree));
        denrees.mettreAJour(avecArticle, VersionAgregat.INITIALE);

        // Act
        denrees.mettreAJour(avecArticle.retirerArticle(article.id(), CatalogueFabrique.surVersion(avecArticle)), new VersionAgregat(1));

        // Assert
        List<Boolean> lignes = proprietaire().sql("SELECT est_actif FROM catalogue.article_fournisseur WHERE id = :id")
                .param("id", article.id().valeur()).query(Boolean.class).list();
        assertThat(lignes).containsExactly(false);
    }

    @Test
    void doitRefuserAuRoleApplicatifDeSupprimerUnArticleOuDEnChangerLeProduit() {
        // Act
        List<Boolean> privileges = proprietaire().sql("""
                        SELECT has_table_privilege(:role, 'catalogue.article_fournisseur', 'DELETE')
                            OR has_column_privilege(:role, 'catalogue.article_fournisseur', 'fournisseur_id', 'UPDATE')
                            OR has_column_privilege(:role, 'catalogue.article_fournisseur', 'code_produit', 'UPDATE')
                            OR has_column_privilege(:role, 'catalogue.article_fournisseur', 'locataire_id', 'UPDATE')
                            OR has_table_privilege(:role, 'catalogue.denree', 'DELETE')""")
                .param("role", ROLE_APPLICATION).query(Boolean.class).list();

        // Assert
        assertThat(privileges).containsExactly(false);
    }
}
