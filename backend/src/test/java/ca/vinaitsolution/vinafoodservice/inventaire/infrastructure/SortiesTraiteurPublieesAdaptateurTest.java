package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.SortiesTraiteurPubliees;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Valeur des sorties d'inventaire d'une demande de traiteur servie (VF-48, ADR 0176), lue sous la RLS du tenant. */
class SortiesTraiteurPublieesAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private SortiesTraiteurPubliees sorties;

    private final UUID locataire = UUID.randomUUID();
    private final UUID site = UUID.randomUUID();
    private final UUID demande = UUID.randomUUID();

    @BeforeEach
    void preparer() {
        sortie(demande, 0, "-9.0000");
        sortie(demande, 1, "-3.2550");
        sortie(UUID.randomUUID(), 0, "-100.0000");
    }

    @Test
    void doitAdditionnerLesSortiesDesArticlesDeLaDemandeSeulement() {
        // Act
        BigDecimal valeur = sorties.valeur(new LocataireId(locataire), new SortiesTraiteurPubliees.ServiceServi(site, demande, 2));

        // Assert
        assertThat(valeur).isEqualByComparingTo("12.255");
    }

    @Test
    void doitValoirZeroSansArticleOuPourUnAutreTenant() {
        // Act
        List<BigDecimal> valeurs = List.of(
                sorties.valeur(new LocataireId(locataire), new SortiesTraiteurPubliees.ServiceServi(site, demande, 0)),
                sorties.valeur(new LocataireId(UUID.randomUUID()), new SortiesTraiteurPubliees.ServiceServi(site, demande, 2)));

        // Assert
        assertThat(valeurs).allSatisfy(valeur -> assertThat(valeur).isEqualByComparingTo("0"));
    }

    @Test
    void doitRefuserPlusDeTrenteArticles() {
        // Arrange
        SortiesTraiteurPubliees.ServiceServi service = new SortiesTraiteurPubliees.ServiceServi(site, demande, 31);
        LocataireId tenant = new LocataireId(locataire);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> sorties.valeur(tenant, service));
    }

    private void sortie(UUID origine, int rang, String valeur) {
        proprietaire().sql("""
                INSERT INTO inventaire.mouvement (locataire_id, id, site_id, denree_id, nature, quantite, unite_id, cout_unitaire, valeur,
                                                  origine_type, origine_id, auteur, survenu_le)
                VALUES (:t, :id, :site, :denree, 'SORTIE_TRAITEUR', -1.000, :unite, 1.000000, :valeur, 'TRAITEUR', :origine, 'essai', now())
                """).param("t", locataire).param("id", UUID.randomUUID()).param("site", site).param("denree", UUID.randomUUID())
                .param("unite", UUID.randomUUID()).param("valeur", new BigDecimal(valeur))
                .param("origine", OrigineMouvement.traiteur(origine, rang).id()).update();
    }
}
