package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ChiffragesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsChiffreVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Chiffrage des mets vu de la simulation sur PostgreSQL réel (VF-20, ADR 0152) : le port publié du coût de revient donne, par
 * ingrédient, la quantité en unité principale et le coût unitaire de l'offre retenue ; le menu les ramène à la portion.
 */
class ChiffragesMenuAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private ChiffragesMenu chiffrages;

    private CoutJeuEssai jeu;
    private LocataireId locataire;

    @BeforeEach
    void preparerLeJeu() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        locataire = new LocataireId(jeu.locataire);
    }

    private Map<RecetteId, MetsChiffreVue> lire() {
        return chiffrages.chiffrages(locataire, new SiteId(jeu.site), CoutJeuEssai.JOUR,
                Set.of(new RecetteId(jeu.saute), new RecetteId(jeu.pouletCreme), new RecetteId(jeu.crepes)));
    }

    @Test
    void doitChiffrerLesSeulesRecettesActivesDemandees() {
        // Act
        Map<RecetteId, MetsChiffreVue> lus = lire();

        // Assert
        assertThat(lus).containsOnlyKeys(new RecetteId(jeu.saute), new RecetteId(jeu.pouletCreme));
        assertThat(lus.get(new RecetteId(jeu.saute)).nom()).isEqualTo("Sauté");
    }

    @Test
    void doitRamenerLaQuantiteALaPortionEnUnitePrincipaleAvecLeCoutUnitaireDeLOffre() {
        // Act
        MetsChiffreVue saute = lire().get(new RecetteId(jeu.saute));

        // Assert
        assertThat(saute.ingredients()).hasSize(2).first().satisfies(poulet -> {
            assertThat(poulet.denreeId()).isEqualTo(jeu.poulet);
            assertThat(poulet.unitePrincipaleId()).contains(jeu.kg);
            assertThat(poulet.quantiteParPortion()).get().satisfies(quantite -> assertThat(quantite).isEqualByComparingTo("0.15"));
            assertThat(poulet.coutUnitaire()).get().satisfies(cout -> assertThat(cout).isPositive());
        });
        assertThat(saute.ingredients().get(1).quantiteParPortion()).get()
                .satisfies(quantite -> assertThat(quantite).isEqualByComparingTo("0.03"));
    }

    @Test
    void doitTaireLeCoutUnitaireDUnIngredientSansOffre() {
        // Act
        MetsChiffreVue pouletCreme = lire().get(new RecetteId(jeu.pouletCreme));

        // Assert
        assertThat(pouletCreme.ingredients()).filteredOn(ingredient -> ingredient.denreeId().equals(jeu.farine)).singleElement()
                .extracting(MetsChiffreVue.Ingredient::coutUnitaire).isEqualTo(Optional.<BigDecimal>empty());
    }
}
