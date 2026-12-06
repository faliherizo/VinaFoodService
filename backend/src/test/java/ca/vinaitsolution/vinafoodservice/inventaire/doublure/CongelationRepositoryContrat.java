package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.LotsFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Congelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.RetraitCongelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.CongelationRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.LotRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.LotsFabrique.JOUR;
import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du registre de congélation (VF-12 ; ADR 0133), exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface CongelationRepositoryContrat {

    CongelationRepository congelations();

    /** Les lots, pour qu'une denrée congelée désigne un lot existant (clé étrangère de la table). */
    LotRepository lots();

    @Test
    default void doitRelireUnSurplusCongeleTelQuIlAEteInscrit() {
        // Arrange
        Congelation congelation = LotsFabrique.surplus(ecriture(), new SurplusId(UUID.randomUUID()), "12");
        congelations().ajouter(congelation);

        // Act
        Optional<Congelation> relue = congelations().congelation(congelation.ecriture().locataire(), congelation.id());

        // Assert
        assertThat(relue).get().usingRecursiveComparison().withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .isEqualTo(congelation);
    }

    @Test
    default void doitRelireUneDenreeCongeleeAvecSonLot() {
        // Arrange
        Ecriture ecriture = ecriture();
        Lot lot = LotsFabrique.lot(ecriture, InventaireFabrique.denree(), InventaireFabrique.unite(), JOUR.plusMonths(3));
        lots().ajouter(lot);
        Congelation congelation = LotsFabrique.denree(ecriture, lot, "4.5");
        congelations().ajouter(congelation);

        // Act
        Optional<Congelation> relue = congelations().congelation(ecriture.locataire(), congelation.id());

        // Assert
        assertThat(relue).get().usingRecursiveComparison().withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .isEqualTo(congelation);
    }

    @Test
    default void doitIgnorerUneInscriptionDUnAutreTenant() {
        // Arrange
        Congelation congelation = LotsFabrique.surplus(ecriture(), new SurplusId(UUID.randomUUID()), "12");
        congelations().ajouter(congelation);

        // Act
        Optional<Congelation> ailleurs = congelations().congelation(InventaireFabrique.locataire(), congelation.id());

        // Assert
        assertThat(ailleurs).isEmpty();
    }

    @Test
    default void doitSommerLesRetraitsDUneInscription() {
        // Arrange
        Congelation congelation = LotsFabrique.surplus(ecriture(), new SurplusId(UUID.randomUUID()), "12");
        congelations().ajouter(congelation);
        congelations().retirer(new RetraitCongelation(UUID.randomUUID(), congelation.id(), new BigDecimal("4"), congelation.ecriture()));
        congelations().retirer(new RetraitCongelation(UUID.randomUUID(), congelation.id(), new BigDecimal("1.5"), congelation.ecriture()));

        // Act
        BigDecimal retire = congelations().retire(congelation.ecriture().locataire(), congelation.id());

        // Assert
        assertThat(retire).isEqualByComparingTo("5.5");
        assertThat(congelations().retire(InventaireFabrique.locataire(), congelation.id())).isEqualByComparingTo("0");
    }

    @Test
    default void doitSommerLesPortionsCongeleesDUnSurplusDansSonTenant() {
        // Arrange
        Ecriture ecriture = ecriture();
        SurplusId surplus = new SurplusId(UUID.randomUUID());
        congelations().ajouter(LotsFabrique.surplus(ecriture, surplus, "6"));
        congelations().ajouter(LotsFabrique.surplus(ecriture, surplus, "2"));
        congelations().ajouter(LotsFabrique.surplus(ecriture, new SurplusId(UUID.randomUUID()), "9"));

        // Act
        BigDecimal congele = congelations().congeleDuSurplus(ecriture.locataire(), surplus);

        // Assert
        assertThat(congele).isEqualByComparingTo("8");
        assertThat(congelations().congeleDuSurplus(InventaireFabrique.locataire(), surplus)).isEqualByComparingTo("0");
    }

    private static Ecriture ecriture() {
        return LotsFabrique.ecriture(InventaireFabrique.locataire(), InventaireFabrique.site());
    }
}
