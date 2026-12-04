package ca.vinaitsolution.vinafoodservice.tarification.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.LignePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ListePrixRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.MotifRejet;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.ListePrixRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du dépôt des listes de prix contre PostgreSQL, et ce que seule la base garantit (ADR 0112) : les lignes appliquées et
 * acceptées ajoutent leur prix, les autres non, et le rôle applicatif ne peut ni modifier ni supprimer un prix.
 */
class ListePrixRepositoryAdaptateurTest extends IntegrationPostgres implements ListePrixRepositoryContrat {

    private static final String PRIX_DE_LA_LISTE = "SELECT montant FROM tarification.prix WHERE liste_id = :liste ORDER BY numero_ligne";

    @Autowired
    private ListePrixRepository listes;

    @Override
    public ListePrixRepository listes() {
        return listes;
    }

    @Test
    void doitAjouterLePrixDesSeulesLignesAppliquees() {
        // Arrange
        ListePrix liste = TarificationFabrique.liste(TarificationFabrique.locataire(), TarificationFabrique.appliquee(2, "DN-1", "12.5"),
                TarificationFabrique.enQuarantaine(3, "DN-2"));

        // Act
        listes.ajouter(liste);

        // Assert
        assertThat(prix(liste)).usingElementComparator(BigDecimal::compareTo).containsExactly(new BigDecimal("12.5"));
    }

    @Test
    void doitAjouterLePrixDUneLigneAccepteeMaisPasDUneLigneRejetee() {
        // Arrange
        LocataireId locataire = TarificationFabrique.locataire();
        ListePrix liste = TarificationFabrique.liste(locataire, TarificationFabrique.enQuarantaine(2, "DN-1"),
                TarificationFabrique.enQuarantaine(3, "DN-2"));
        listes.ajouter(liste);
        ListePrix acceptee = liste.examiner(2, Optional.empty(), TarificationFabrique.surVersion(liste));
        ListePrix examinee = acceptee.examiner(3, Optional.of(new MotifRejet("Prix erroné")), TarificationFabrique.surVersion(acceptee));

        // Act
        listes.mettreAJour(examinee, VersionAgregat.INITIALE);

        // Assert
        assertThat(prix(liste)).hasSize(1);
    }

    @Test
    void doitEnregistrerUneVariationExtremeSansDepasserLaColonne() {
        // Arrange
        LignePrix bond = LignePrix.controlee(2, new LignePrix.Saisie("DN-1", "1000000"), new LignePrix.Controle(
                TarificationFabrique.article("DN-1"), TarificationFabrique.montant("1000000"),
                Optional.of(TarificationFabrique.montant("0.50")), Optional.empty()), SeuilVariation.PAR_DEFAUT);
        ListePrix liste = TarificationFabrique.liste(TarificationFabrique.locataire(), bond);

        // Act
        listes.ajouter(liste);

        // Assert
        assertThat(proprietaire().sql("SELECT variation FROM tarification.ligne_liste_prix WHERE liste_id = :liste")
                .param("liste", liste.entete().id().valeur()).query(BigDecimal.class).single())
                .isEqualByComparingTo("199999900.0");
    }

    @Test
    void doitRefuserAuRoleApplicatifDeModifierOuSupprimerUnPrixOuUneListe() {
        // Act
        List<Boolean> privileges = proprietaire().sql("""
                        SELECT has_table_privilege(:role, 'tarification.prix', 'UPDATE')
                            OR has_table_privilege(:role, 'tarification.prix', 'DELETE')
                            OR has_table_privilege(:role, 'tarification.liste_prix', 'DELETE')
                            OR has_table_privilege(:role, 'tarification.ligne_liste_prix', 'DELETE')
                            OR has_column_privilege(:role, 'tarification.ligne_liste_prix', 'prix', 'UPDATE')
                            OR has_column_privilege(:role, 'tarification.liste_prix', 'fournisseur_id', 'UPDATE')
                            OR has_table_privilege(:role, 'tarification.prix_convenu', 'UPDATE')
                            OR has_table_privilege(:role, 'tarification.contrat', 'DELETE')""")
                .param("role", ROLE_APPLICATION).query(Boolean.class).list();

        // Assert
        assertThat(privileges).containsExactly(false);
    }

    private static List<BigDecimal> prix(ListePrix liste) {
        return proprietaire().sql(PRIX_DE_LA_LISTE).param("liste", liste.entete().id().valeur()).query(BigDecimal.class).list();
    }
}
