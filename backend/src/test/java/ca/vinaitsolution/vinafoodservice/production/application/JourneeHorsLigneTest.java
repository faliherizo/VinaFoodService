package ca.vinaitsolution.vinafoodservice.production.application;

import ca.vinaitsolution.vinafoodservice.production.application.vue.JourneeHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.production.doublure.BancProduction;
import ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.publication.adaptateur.RegistresProductionHorsLigneAdaptateur;
import org.junit.jupiter.api.Test;

import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.JOUR;
import static org.assertj.core.api.Assertions.assertThat;

/** Journée de production téléchargée par la tablette (VF-40) : un site illisible n'a aucune production, sans erreur ni fuite. */
class JourneeHorsLigneTest {

    private final BancProduction banc = new BancProduction();
    private final RegistresProductionHorsLigneAdaptateur registres = new RegistresProductionHorsLigneAdaptateur(
            new RegistresProductionHorsLigneAdaptateur.Lectures(banc.registres, banc.sources, banc.registres),
            new RegistresProductionHorsLigneAdaptateur.Commandes(banc.production(), banc.surplus()));

    private void produire() {
        banc.registres.enregistrer(ProductionFabrique.production(banc.locataire, ProductionFabrique.repas(banc.camp,
                new TypeRepasId(banc.diner)), banc.poulet, ProductionFabrique.quantites("60", "62", "50")));
    }

    @Test
    void doitRendreLesProductionsDuSiteDemande() {
        // Arrange
        produire();

        // Act
        JourneeHorsLigneVue journee = registres.journee(banc.locataire, banc.camp.valeur().toString(), JOUR);

        // Assert
        assertThat(journee.productions()).singleElement().extracting(JourneeHorsLigneVue.ProductionDuJour::recetteId)
                .isEqualTo(banc.poulet.valeur());
    }

    @Test
    void doitRendreUneJourneeSansProductionPourUnIdentifiantDeSiteIllisible() {
        // Arrange
        produire();

        // Act
        JourneeHorsLigneVue journee = registres.journee(banc.locataire, "pas-un-identifiant", JOUR);

        // Assert
        assertThat(journee.productions()).isEmpty();
        assertThat(journee.typesRepas()).extracting(JourneeHorsLigneVue.TypeRepas::id).containsExactly(banc.diner);
    }
}
