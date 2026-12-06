package ca.vinaitsolution.vinafoodservice.inventaire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.MouvementInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Valorisation;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class MouvementInventaireTest {

    private static final Valorisation NULLE = new Valorisation(BigDecimal.ZERO, BigDecimal.ZERO);

    @Test
    void doitRefuserUneQuantiteDontLeSigneContreditLaNature() {
        // Arrange
        DemandeMouvement perte = InventaireFabrique.sortie(InventaireFabrique.denree(), NatureMouvement.PERTE, "2");

        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class,
                () -> InventaireFabrique.mouvement(InventaireFabrique.locataire(), InventaireFabrique.site(), perte, NULLE));

        // Assert
        assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("quantite", BornesQuantite.QUANTITE_INVALIDE));
    }

    @Test
    void doitExigerUnMotifOuUneOriginePourUnAjustement() {
        // Arrange
        DemandeMouvement ajustement = InventaireFabrique.sortie(InventaireFabrique.denree(), NatureMouvement.AJUSTEMENT, "-1");

        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class,
                () -> InventaireFabrique.mouvement(InventaireFabrique.locataire(), InventaireFabrique.site(), ajustement, NULLE));

        // Assert
        assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("motifId", MouvementInventaire.MOTIF_REQUIS));
    }

    @Test
    void doitAccepterUnAjustementMotive() {
        // Arrange
        DemandeMouvement motive = InventaireFabrique.ajustement(InventaireFabrique.denree(), "-1");

        // Act
        MouvementInventaire premier = InventaireFabrique.mouvement(InventaireFabrique.locataire(), InventaireFabrique.site(), motive, NULLE);

        // Assert
        assertThat(premier.demande().justification().motif()).isPresent();
    }

    @Test
    void doitAccepterUnAjustementIssuDUnePrise() {
        // Arrange
        DemandeMouvement dePrise = new DemandeMouvement(InventaireFabrique.denree(), NatureMouvement.AJUSTEMENT, q("0.5"),
                InventaireFabrique.unite(), Optional.empty(),
                DemandeMouvement.Justification.parOrigine(new OrigineMouvement(TypeOrigine.PRISE, UUID.randomUUID())));

        // Act
        MouvementInventaire second = InventaireFabrique.mouvement(InventaireFabrique.locataire(), InventaireFabrique.site(), dePrise, NULLE);

        // Assert
        assertThat(second.demande().justification().origine()).map(OrigineMouvement::type).contains(TypeOrigine.PRISE);
    }

    @Test
    void doitAccepterUneSortieSansJustification() {
        // Arrange
        DemandeMouvement sortie = InventaireFabrique.sortie(InventaireFabrique.denree(), NatureMouvement.SORTIE_TRAITEUR, "-1");

        // Act
        MouvementInventaire mouvement = InventaireFabrique.mouvement(InventaireFabrique.locataire(), InventaireFabrique.site(), sortie, NULLE);

        // Assert
        assertThat(mouvement.demande().nature()).isEqualTo(NatureMouvement.SORTIE_TRAITEUR);
    }
}
