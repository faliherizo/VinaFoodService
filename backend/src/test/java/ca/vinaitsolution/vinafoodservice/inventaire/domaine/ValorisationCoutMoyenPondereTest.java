package ca.vinaitsolution.vinafoodservice.inventaire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueValorisation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueValorisationCoutMoyenPondere;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Valorisation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Optional;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class ValorisationCoutMoyenPondereTest {

    private final PolitiqueValorisation politique = new PolitiqueValorisationCoutMoyenPondere();
    private final DenreeId farine = InventaireFabrique.denree();

    @Test
    void doitValoriserUneEntreeASonCoutDAchat() {
        // Arrange
        DemandeMouvement entree = InventaireFabrique.entree(farine, "25", "1.80");

        // Act
        Valorisation valorisation = politique.valoriser(entree, Position.VIDE);

        // Assert
        assertThat(valorisation.coutUnitaire()).isEqualByComparingTo("1.80");
        assertThat(valorisation.valeur()).isEqualTo(q("45.0000"));
    }

    @Test
    void doitValoriserUneSortieAuCoutMoyenDeLaPosition() {
        // Arrange
        Position position = new Position(q("30"), q("60"), Optional.of(q("2.20")));
        DemandeMouvement sortie = InventaireFabrique.sortie(farine, NatureMouvement.SORTIE_PRODUCTION, "-4");

        // Act
        Valorisation valorisation = politique.valoriser(sortie, position);

        // Assert
        assertThat(valorisation.coutUnitaire()).isEqualByComparingTo("2");
        assertThat(valorisation.valeur()).isEqualTo(q("-8.0000"));
    }

    @Test
    void doitEmporterToutLeResteQuandLaSortieVideLaPosition() {
        // Arrange
        Position position = new Position(q("3"), q("10"), Optional.empty());
        DemandeMouvement perte = InventaireFabrique.sortie(farine, NatureMouvement.PERTE, "-3");

        // Act
        Valorisation valorisation = politique.valoriser(perte, position);

        // Assert
        assertThat(valorisation.valeur()).isEqualByComparingTo("-10");
    }

    @Test
    void doitValoriserUnTransfertEntrantSansCoutAuCoutMoyen() {
        // Arrange
        Position position = new Position(q("2"), q("8"), Optional.empty());
        DemandeMouvement transfert = InventaireFabrique.sortie(farine, NatureMouvement.TRANSFERT, "1");

        // Act
        Valorisation valorisation = politique.valoriser(transfert, position);

        // Assert
        assertThat(valorisation.coutUnitaire()).isEqualByComparingTo("4");
        assertThat(valorisation.valeur()).isEqualByComparingTo("4");
    }

    @Test
    void doitValoriserUnTransfertEntrantASonCoutQuandIlEnPorteUn() {
        // Arrange
        DemandeMouvement transfert = new DemandeMouvement(farine, NatureMouvement.TRANSFERT, q("2"), InventaireFabrique.unite(),
                Optional.of(q("3")), new DemandeMouvement.Justification(Optional.empty(), Optional.empty()));

        // Act
        Valorisation valorisation = politique.valoriser(transfert, Position.VIDE);

        // Assert
        assertThat(valorisation.valeur()).isEqualByComparingTo("6");
    }

    @Test
    void doitExigerLeCoutDUneEntree() {
        // Arrange
        DemandeMouvement entree = new DemandeMouvement(farine, NatureMouvement.ENTREE, q("2"), InventaireFabrique.unite(),
                Optional.empty(), new DemandeMouvement.Justification(Optional.empty(), Optional.empty()));

        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class, () -> politique.valoriser(entree, Position.VIDE));

        // Assert
        assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("coutUnitaire", PolitiqueValorisationCoutMoyenPondere.COUT_REQUIS));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "1000000.01"})
    void doitRefuserUnCoutHorsBornes(String cout) {
        // Arrange
        DemandeMouvement entree = InventaireFabrique.entree(farine, "2", cout);

        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class, () -> politique.valoriser(entree, Position.VIDE));

        // Assert
        assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("coutUnitaire", PolitiqueValorisationCoutMoyenPondere.COUT_INVALIDE));
    }

    @ParameterizedTest
    @CsvSource({"2,0,0", "1,1000000,1000000"})
    void doitAccepterUnCoutNulOuMaximal(String quantite, String cout, String valeurAttendue) {
        // Arrange
        DemandeMouvement entree = InventaireFabrique.entree(farine, quantite, cout);

        // Act
        BigDecimal valeur = politique.valoriser(entree, Position.VIDE).valeur();

        // Assert
        assertThat(valeur).isEqualByComparingTo(valeurAttendue);
    }
}
