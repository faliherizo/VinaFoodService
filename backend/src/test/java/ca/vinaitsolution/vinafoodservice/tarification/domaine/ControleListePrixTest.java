package ca.vinaitsolution.vinafoodservice.tarification.domaine;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.LignePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.service.ControleListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ErreurLigne;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.LigneSaisie;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.StatutLigne;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Variation;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** Contrôle des lignes d'une liste de prix (VF-03, CA-2 et CA-5) : article actif, une seule fois, prix valide, variation au seuil. */
class ControleListePrixTest {

    private static final String INCONNU = "tarification.ligne.article-inconnu";
    private static final String DOUBLON = "tarification.ligne.doublon";
    private static final ArticleRetenu POULET = TarificationFabrique.article("DN-1");
    private static final ArticleRetenu LAIT = TarificationFabrique.article("DN-2");

    private final ControleListePrix controle = new ControleListePrix(Map.of("DN-1", POULET, "DN-2", LAIT),
            Map.of(LAIT.article(), TarificationFabrique.montant("10")), new SeuilVariation(20));

    @Test
    void doitAppliquerUneLigneReconnueSansPrixAnterieur() {
        // Act
        List<LignePrix> lignes = controle.controler(List.of(saisie(2, "DN-1", "4,5")));

        // Assert
        assertThat(lignes).singleElement().isEqualTo(new LignePrix(2, new LignePrix.Saisie("DN-1", "4,5"), Optional.of(
                new LignePrix.Controle(POULET, TarificationFabrique.montant("4.5"), Optional.empty(), Optional.empty())),
                StatutLigne.APPLIQUEE, List.of(), Optional.empty()));
    }

    @Test
    void doitComparerAuPrixEnVigueurEtAuSeuilDuTenant() {
        // Act
        List<LignePrix> lignes = controle.controler(List.of(saisie(2, "DN-2", "12.1")));

        // Assert
        assertThat(lignes).singleElement().extracting(LignePrix::statut, l -> l.controle().orElseThrow().ancien(),
                l -> l.controle().orElseThrow().variation()).containsExactly(StatutLigne.EN_QUARANTAINE,
                Optional.of(TarificationFabrique.montant("10")), Optional.of(new Variation(new BigDecimal("21.0"))));
    }

    @Test
    void doitGarderLErreurDeLectureDUneLigneIllisible() {
        // Arrange
        ErreurLigne formule = new ErreurLigne(Optional.of("prix"), "integration.ligne.formule");

        // Act
        List<LignePrix> lignes = controle.controler(List.of(new LigneSaisie(3, "DN-1", "=1+1", Optional.of(formule))));

        // Assert
        assertThat(lignes).singleElement().extracting(LignePrix::statut, LignePrix::erreurs, LignePrix::controle)
                .containsExactly(StatutLigne.EN_ERREUR, List.of(formule), Optional.empty());
    }

    @Test
    void doitSignalerUnArticleInconnuEtUnPrixInvalideSurLeursColonnes() {
        // Act
        List<LignePrix> lignes = controle.controler(List.of(saisie(2, "DN-9", "1.12345"), saisie(3, "DN-1", "0")));

        // Assert
        assertThat(lignes).extracting(LignePrix::numero, LignePrix::statut, LignePrix::erreurs).containsExactly(
                tuple(2, StatutLigne.EN_ERREUR, List.of(erreur("code_produit", INCONNU), erreur("prix", TarificationFabrique.PRIX_INVALIDE))),
                tuple(3, StatutLigne.EN_ERREUR, List.of(erreur("prix", TarificationFabrique.PRIX_INVALIDE))));
    }

    @Test
    void doitSignalerUnDoublonPourUnCodeConnuEtUnInconnuChaqueFoisQuIlRevient() {
        // Act
        List<LignePrix> lignes = controle.controler(List.of(saisie(2, "DN-1", "4"), saisie(3, "DN-9", "4"), saisie(4, "DN-1", "5"),
                saisie(5, "DN-9", "5")));

        // Assert
        assertThat(lignes).extracting(LignePrix::numero, LignePrix::erreurs).containsExactly(tuple(2, List.of()),
                tuple(3, List.of(erreur("code_produit", INCONNU))), tuple(4, List.of(erreur("code_produit", DOUBLON))),
                tuple(5, List.of(erreur("code_produit", INCONNU))));
    }

    @Test
    void doitTronquerLaSaisieRapportee() {
        // Act
        List<LignePrix> lignes = controle.controler(List.of(saisie(2, "X".repeat(60), "4")));

        // Assert
        assertThat(lignes).singleElement().extracting(l -> l.saisie().codeProduit()).isEqualTo("X".repeat(40));
    }

    @Test
    void doitNommerSesColonnes() {
        // Act
        List<String> colonnes = List.of(ControleListePrix.COLONNE_CODE, ControleListePrix.COLONNE_PRIX);

        // Assert
        assertThat(colonnes).containsExactly("code_produit", "prix");
    }

    private static LigneSaisie saisie(int numero, String code, String prix) {
        return new LigneSaisie(numero, code, prix, Optional.empty());
    }

    private static ErreurLigne erreur(String colonne, String code) {
        return new ErreurLigne(Optional.of(colonne), code);
    }
}
