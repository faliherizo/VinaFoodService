package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.MouvementInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.MouvementRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Valorisation;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du journal des mouvements, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface MouvementRepositoryContrat {

    MouvementRepository mouvements();

    @Test
    default void doitCumulerLaQuantiteEtLaValeurEtRetenirLeDernierCoutEntrant() {
        // Arrange
        LocataireId locataire = InventaireFabrique.locataire();
        SiteId site = InventaireFabrique.site();
        DenreeId farine = InventaireFabrique.denree();
        mouvements().ajouter(InventaireFabrique.mouvement(locataire, site, InventaireFabrique.entree(farine, "10", "2"),
                new Valorisation(q("2"), q("20"))));
        mouvements().ajouter(InventaireFabrique.mouvement(new Ecriture(locataire, site, InventaireFabrique.CHEF,
                InventaireFabrique.LE.plusSeconds(60)), InventaireFabrique.entree(farine, "10", "3"), new Valorisation(q("3"), q("30"))));
        mouvements().ajouter(InventaireFabrique.mouvement(new Ecriture(locataire, site, InventaireFabrique.CHEF,
                InventaireFabrique.LE.plusSeconds(120)), InventaireFabrique.sortie(farine, NatureMouvement.SORTIE_PRODUCTION, "-4"),
                new Valorisation(q("2.5"), q("-10"))));

        // Act
        Position position = mouvements().position(locataire, site, farine);

        // Assert
        assertThat(position.quantite()).isEqualByComparingTo("16");
        assertThat(position.valeur()).isEqualByComparingTo("40");
        assertThat(position.dernierCoutEntrant()).get().satisfies(cout -> assertThat(cout).isEqualByComparingTo("3"));
    }

    @Test
    default void doitRendreUnePositionVidePourUneDenreeSansMouvement() {
        // Act
        Position position = mouvements().position(InventaireFabrique.locataire(), InventaireFabrique.site(), InventaireFabrique.denree());

        // Assert
        assertThat(position).isEqualTo(Position.VIDE);
    }

    @Test
    default void doitListerLesPositionsDuSiteSeulementDansSonTenant() {
        // Arrange
        LocataireId locataire = InventaireFabrique.locataire();
        SiteId site = InventaireFabrique.site();
        DenreeId farine = InventaireFabrique.denree();
        DenreeId lait = InventaireFabrique.denree();
        mouvements().ajouter(InventaireFabrique.mouvement(locataire, site, InventaireFabrique.entree(farine, "1", "2"),
                new Valorisation(q("2"), q("2"))));
        mouvements().ajouter(InventaireFabrique.mouvement(locataire, site, InventaireFabrique.ajustement(lait, "-1"),
                new Valorisation(q("0"), q("0"))));
        mouvements().ajouter(InventaireFabrique.mouvement(locataire, InventaireFabrique.site(), InventaireFabrique.entree(farine, "5", "2"),
                new Valorisation(q("2"), q("10"))));

        // Act
        Map<DenreeId, Position> positions = mouvements().positions(locataire, site);

        // Assert
        assertThat(positions).containsOnlyKeys(farine, lait);
        assertThat(positions.get(lait).quantite()).isEqualByComparingTo("-1");
        assertThat(positions.get(lait).dernierCoutEntrant()).isEmpty();
    }

    @Test
    default void doitNeListerAucunePositionDuSiteDansUnAutreTenant() {
        // Arrange
        MouvementInventaire mouvement = entreeEnregistree();

        // Act
        Map<DenreeId, Position> autreTenant = mouvements().positions(InventaireFabrique.locataire(), mouvement.ecriture().site());

        // Assert
        assertThat(autreTenant).isEmpty();
    }

    @Test
    default void doitReconnaitreUneOrigineDejaEnregistreePourLaDenree() {
        // Arrange
        MouvementInventaire mouvement = entreeEnregistree();

        // Act
        boolean existe = mouvements().existe(mouvement.ecriture().locataire(), mouvement.ecriture().site(), origine(mouvement),
                mouvement.demande().denree());

        // Assert
        assertThat(existe).isTrue();
        assertThat(mouvement.demande().justification().motif()).isEqualTo(Optional.empty());
    }

    @Test
    default void doitDistinguerLaMemeOriginePourUneAutreDenree() {
        // Arrange
        MouvementInventaire mouvement = entreeEnregistree();

        // Act
        boolean autreDenree = mouvements().existe(mouvement.ecriture().locataire(), mouvement.ecriture().site(), origine(mouvement),
                InventaireFabrique.denree());

        // Assert
        assertThat(autreDenree).isFalse();
    }

    @Test
    default void doitDistinguerLaMemeOriginePourUnAutreSite() {
        // Arrange
        MouvementInventaire mouvement = entreeEnregistree();

        // Act
        boolean autreSite = mouvements().existe(mouvement.ecriture().locataire(), InventaireFabrique.site(), origine(mouvement),
                mouvement.demande().denree());

        // Assert
        assertThat(autreSite).isFalse();
    }

    @Test
    default void doitIgnorerLaMemeOrigineDansUnAutreTenant() {
        // Arrange
        MouvementInventaire mouvement = entreeEnregistree();

        // Act
        boolean autreTenant = mouvements().existe(InventaireFabrique.locataire(), mouvement.ecriture().site(), origine(mouvement),
                mouvement.demande().denree());

        // Assert
        assertThat(autreTenant).isFalse();
    }

    private MouvementInventaire entreeEnregistree() {
        DemandeMouvement entree = InventaireFabrique.entree(InventaireFabrique.denree(), "1", "2");
        MouvementInventaire mouvement = InventaireFabrique.mouvement(InventaireFabrique.locataire(), InventaireFabrique.site(), entree,
                new Valorisation(q("2"), q("2")));
        mouvements().ajouter(mouvement);
        return mouvement;
    }

    private static OrigineMouvement origine(MouvementInventaire mouvement) {
        return mouvement.demande().justification().origine().orElseThrow();
    }
}
