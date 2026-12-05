package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Coûts des mets vus du menu sur PostgreSQL réel (VF-08, ADR 0121) : le port publié du coût de revient chiffre les recettes nommées
 * comme l'écran du coût (même jeu d'essai que VF-06), à la date et au site demandés.
 */
class CoutsMenuAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private CoutsMenu couts;

    private CoutJeuEssai jeu;
    private LocataireId locataire;

    @BeforeEach
    void preparerLeJeu() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        locataire = new LocataireId(jeu.locataire);
    }

    @Test
    void doitChiffrerLesSeulesRecettesActivesDemandeesAuxPrixDuSite() {
        // Act
        Map<RecetteId, CoutMetsVue> lus = couts.couts(locataire, new SiteId(jeu.site), CoutJeuEssai.JOUR,
                Set.of(new RecetteId(jeu.saute), new RecetteId(jeu.pouletCreme), new RecetteId(jeu.crepes)));

        // Assert
        assertThat(lus).containsOnlyKeys(new RecetteId(jeu.saute), new RecetteId(jeu.pouletCreme));
        assertThat(lus.get(new RecetteId(jeu.saute))).satisfies(saute -> assertThat(saute.coutParPortion()).isEqualByComparingTo("0.79"))
                .extracting(CoutMetsVue::estPartiel, CoutMetsVue::intervalle).containsExactly(false, Optional.empty());
        assertThat(lus.get(new RecetteId(jeu.pouletCreme)).estPartiel()).isTrue();
    }

    @Test
    void doitPublierLIntervalleDuTypeDePlatQuandSesBornesSontDefinies() {
        // Arrange
        proprietaire().sql("""
                INSERT INTO cout.bornes_intervalle (locataire_id, type_plat_id, borne_basse, borne_haute, version, modifie_par, modifie_le)
                VALUES (:t, :type, 0.50, 0.70, 1, 'essai', now())
                """).param("t", jeu.locataire).param("type", jeu.casserole).update();

        // Act
        Map<RecetteId, CoutMetsVue> lus = couts.couts(locataire, new SiteId(jeu.site), CoutJeuEssai.JOUR, Set.of(new RecetteId(jeu.saute)));

        // Assert
        assertThat(lus.get(new RecetteId(jeu.saute)).intervalle()).contains("PLUS_CHER");
    }

    @Test
    void doitNeRienChiffrerSansRecetteDemandee() {
        // Act
        Map<RecetteId, CoutMetsVue> lus = couts.couts(locataire, new SiteId(jeu.site), CoutJeuEssai.JOUR, Set.of());

        // Assert
        assertThat(lus).isEmpty();
    }

    @Test
    void doitRefuserUneDemandeDePlusDeCinqCentsRecettes() {
        // Arrange
        Set<UUID> recettes = IntStream.range(0, CoutsPublies.RECETTES_MAX + 1).mapToObj(rang -> UUID.randomUUID()).collect(Collectors.toSet());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new CoutsPublies.Demande(jeu.site, CoutJeuEssai.JOUR, recettes));
    }

    @Test
    void doitDirePartielUnMetsDontAucuneQuantiteNeSeConvertit() {
        // Act
        Map<RecetteId, CoutMetsVue> lus = couts.couts(locataire, new SiteId(jeu.site), CoutJeuEssai.JOUR, Set.of(new RecetteId(jeu.pouding)));

        // Assert
        assertThat(lus.get(new RecetteId(jeu.pouding))).extracting(CoutMetsVue::estPartiel, CoutMetsVue::intervalle)
                .containsExactly(true, Optional.empty());
    }
}
