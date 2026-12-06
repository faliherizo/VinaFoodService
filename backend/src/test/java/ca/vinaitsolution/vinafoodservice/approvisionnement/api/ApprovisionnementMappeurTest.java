package ca.vinaitsolution.vinafoodservice.approvisionnement.api;

import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.BesoinsReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.LacunesReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.mappeur.ApprovisionnementMappeur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BesoinsVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.IngredientInconvertible;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RapportBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RepasDate;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.TypeRepasId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Mappage des besoins : chaque lacune du calcul est nommée dans la réponse, jamais tue. */
class ApprovisionnementMappeurTest {

    private static final LocalDate LUNDI = LocalDate.of(2026, 12, 7);

    @Test
    void doitNommerLesRepasSansPrevisionEtLesIngredientsInconvertibles() {
        // Arrange
        TypeRepasId diner = new TypeRepasId(UUID.randomUUID());
        RecetteId saute = new RecetteId(UUID.randomUUID());
        DenreeId poulet = new DenreeId(UUID.randomUUID());
        RapportBesoins rapport = new RapportBesoins(new PeriodeBesoins(LUNDI, LUNDI.plusDays(1)), "parts-egales", List.of(),
                new RapportBesoins.Lacunes(List.of(LUNDI.plusDays(1)), List.of(new RepasDate(LUNDI, diner)), Set.of(saute),
                        List.of(new IngredientInconvertible(saute, poulet))));

        // Act
        BesoinsReponse reponse = ApprovisionnementMappeur.besoins(new BesoinsVue(rapport, new BesoinsVue.Prevision("moyenne", true),
                Map.of(), false));

        // Assert
        assertThat(reponse.lacunes().joursSansMenu()).containsExactly(LUNDI.plusDays(1));
        assertThat(reponse.lacunes().repasSansPrevision()).containsExactly(new LacunesReponse.RepasLacuneReponse(LUNDI, diner.valeur()));
        assertThat(reponse.lacunes().recettesIntrouvables()).containsExactly(saute.valeur());
        assertThat(reponse.lacunes().ingredientsInconvertibles())
                .containsExactly(new LacunesReponse.IngredientLacuneReponse(saute.valeur(), poulet.valeur()));
    }
}
