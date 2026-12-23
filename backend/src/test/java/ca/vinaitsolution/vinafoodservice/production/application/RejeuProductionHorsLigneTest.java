package ca.vinaitsolution.vinafoodservice.production.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.production.application.port.ReferencesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresProductionHorsLigne;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.production.doublure.BancProduction;
import ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.publication.adaptateur.RegistresProductionHorsLigneAdaptateur;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.JOUR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Production rejouée depuis la tablette (VF-40, ADR 0168) : seule la saisie du même mets, au même repas, par une autre personne
 * après la lecture de la tablette est rendue en conflit ; toute autre saisie passe par la commande du module.
 */
class RejeuProductionHorsLigneTest {

    private static final Acteur CUISINIER = new Acteur("cuisinier");
    private static final Optional<Instant> LU_AVANT_LA_SAISIE = Optional.of(ProductionFabrique.INSTANT.minusSeconds(3_600));

    private final BancProduction banc = new BancProduction();
    private final RegistresProductionHorsLigneAdaptateur registres = new RegistresProductionHorsLigneAdaptateur(
            new RegistresProductionHorsLigneAdaptateur.Lectures(banc.registres, banc.sources, banc.registres),
            new RegistresProductionHorsLigneAdaptateur.Commandes(banc.production(), banc.surplus()));

    RejeuProductionHorsLigneTest() {
        banc.registres.enregistrer(ProductionFabrique.production(banc.locataire, ProductionFabrique.repas(banc.camp,
                new TypeRepasId(banc.diner)), banc.poulet, ProductionFabrique.quantites("60", "62", "50")));
    }

    private RegistresProductionHorsLigne.Production rejouee(UUID typeRepas, UUID recette) {
        return new RegistresProductionHorsLigne.Production(new RegistresProductionHorsLigne.Repas(banc.camp.valeur(), JOUR, typeRepas),
                recette, new RegistresProductionHorsLigne.Portions(new BigDecimal("60"), Optional.of(new BigDecimal("61")),
                Optional.of(new BigDecimal("55")), Optional.empty()), LU_AVANT_LA_SAISIE);
    }

    @Test
    void doitRendreEnConflitLeMemeMetsSaisiParUneAutrePersonneApresLaLecture() {
        // Arrange
        RegistresProductionHorsLigne.Production production = rejouee(banc.diner, banc.poulet.valeur());

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> registres.enregistrerProduction(banc.locataire, production, CUISINIER));
    }

    @Test
    void doitEnregistrerUnAutreMetsDuMemeRepasSansConflit() {
        // Act
        registres.enregistrerProduction(banc.locataire, rejouee(banc.diner, banc.pouding.valeur()), CUISINIER);

        // Assert
        assertThat(banc.registres.productions(banc.locataire, banc.camp, JOUR))
                .extracting(ProductionVue::recetteId, ProductionVue::saisiePar)
                .contains(tuple(banc.pouding.valeur(), CUISINIER.sujet()));
    }

    @Test
    void doitEnregistrerLeMemeMetsAUnAutreRepasSansConflit() {
        // Arrange
        UUID souper = banc.sources.designer(ReferencesProduction.ROLE_REPAS, "SOUPER", true);

        // Act
        registres.enregistrerProduction(banc.locataire, rejouee(souper, banc.poulet.valeur()), CUISINIER);

        // Assert
        assertThat(banc.registres.productions(banc.locataire, banc.camp, JOUR))
                .extracting(ProductionVue::typeRepasId, ProductionVue::saisiePar)
                .contains(tuple(souper, CUISINIER.sujet()));
    }

    @Test
    void doitLaisserLAuteurDeLaSaisieLaCorrigerDepuisLaTablette() {
        // Act
        registres.enregistrerProduction(banc.locataire, rejouee(banc.diner, banc.poulet.valeur()), CHEF);

        // Assert
        assertThat(banc.registres.productions(banc.locataire, banc.camp, JOUR)).singleElement()
                .satisfies(production -> assertThat(production.quantites().servie()).contains(new BigDecimal("55")));
    }
}
