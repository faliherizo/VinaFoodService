package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.menu.domaine.service.SimulateurScenario;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DonneesSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatSimule;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepartitionObservee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDate;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypesOffertsAuRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;
import ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.DEBUT;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.DINER_1;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.POULET;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.RIZ;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.SAUTE;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Répartition des présences d'un repas par la popularité observée (VF-42, ADR 0170) : part du type partagée entre ses mets, ramenée à
 * un tout ; repli à parts égales ; part fixée dont le reste se partage au prorata des parts de base.
 */
class RepartitionObserveeTest {

    private static final TypePlatId PRINCIPAL = new TypePlatId(UUID.fromString("00000000-0000-4000-8000-0000000000e1"));
    private static final TypePlatId ACCOMPAGNEMENT = new TypePlatId(UUID.fromString("00000000-0000-4000-8000-0000000000e2"));
    private static final RepasDate REPAS = new RepasDate(DEBUT, DINER_1);
    private static final TypesOffertsAuRepas CONFIGURATION = new TypesOffertsAuRepas(REPAS, Set.of(PRINCIPAL, ACCOMPAGNEMENT));

    private static RepartitionObservee repartition(Map<TypesOffertsAuRepas, Map<TypePlatId, BigDecimal>> parts) {
        return new RepartitionObservee(Map.of(POULET, PRINCIPAL, RIZ, ACCOMPAGNEMENT, SAUTE, ACCOMPAGNEMENT), parts);
    }

    @Test
    void doitPartagerLaPartDuTypeEntreSesMets() {
        // Arrange
        RepartitionObservee repartition = repartition(Map.of(CONFIGURATION, Map.of(PRINCIPAL, new BigDecimal("0.6"), ACCOMPAGNEMENT,
                new BigDecimal("0.4"))));

        // Act
        RepartitionObservee.Base base = repartition.base(REPAS, List.of(POULET, RIZ, SAUTE));

        // Assert
        assertThat(base.parPopularite()).isTrue();
        assertThat(base.parts().get(POULET)).isEqualByComparingTo("0.6");
        assertThat(base.parts().get(RIZ)).isEqualByComparingTo("0.2");
        assertThat(base.parts().get(SAUTE)).isEqualByComparingTo("0.2");
    }

    @Test
    void doitRamenerAUnToutDesPartsPrevuesQuiNeLeFontPas() {
        // Arrange
        RepartitionObservee repartition = repartition(Map.of(CONFIGURATION, Map.of(PRINCIPAL, new BigDecimal("0.3"), ACCOMPAGNEMENT,
                new BigDecimal("0.1"))));

        // Act
        RepartitionObservee.Base base = repartition.base(REPAS, List.of(POULET, RIZ));

        // Assert
        assertThat(base.parts().get(POULET)).isEqualByComparingTo("0.75");
        assertThat(base.parts().get(RIZ)).isEqualByComparingTo("0.25");
    }

    @Test
    void doitRevenirAuxPartsEgalesSansPopulariteEstimee() {
        // Arrange
        RepartitionObservee repartition = repartition(Map.of());

        // Act
        RepartitionObservee.Base base = repartition.base(REPAS, List.of(POULET, RIZ));

        // Assert
        assertThat(base.parPopularite()).isFalse();
        assertThat(base.parts().get(POULET)).isEqualByComparingTo("0.5");
    }

    @Test
    void doitRevenirAuxPartsEgalesQuandLesPartsPrevuesSontNulles() {
        // Arrange
        RepartitionObservee repartition = repartition(Map.of(CONFIGURATION, Map.of(PRINCIPAL, BigDecimal.ZERO)));

        // Act
        RepartitionObservee.Base base = repartition.base(REPAS, List.of(POULET, RIZ));

        // Assert
        assertThat(base.parPopularite()).isFalse();
        assertThat(base.parts().get(RIZ)).isEqualByComparingTo("0.5");
    }

    @Test
    void doitNeRienEstimerPourUnSeulTypeOuUnMetsSansType() {
        // Arrange
        RepartitionObservee repartition = repartition(Map.of());
        RecetteId inconnu = new RecetteId(UUID.randomUUID());

        // Act
        List<Optional<TypesOffertsAuRepas>> configurations = Stream.of(List.of(RIZ, SAUTE), List.of(POULET, inconnu), List.of(POULET, RIZ))
                .map(choix -> repartition.configuration(REPAS, choix)).toList();

        // Assert
        assertThat(configurations).containsExactly(Optional.empty(), Optional.empty(), Optional.of(CONFIGURATION));
    }

    @Test
    void doitRevenirAuxPartsEgalesSansPopulariteLue() {
        // Act
        RepartitionObservee.Base base = RepartitionObservee.aucune().base(REPAS, List.of(POULET, RIZ));

        // Assert
        assertThat(base.parPopularite()).isFalse();
    }

    @Test
    void doitPartagerLeResteDUnePartFixeeAuProrataDesPartsDeBase() {
        // Arrange
        EtatSimule etat = new EtatSimule(Map.of(), List.of(), Map.of(), Map.of(SAUTE, new BigDecimal("0.5")));
        Map<RecetteId, BigDecimal> base = Map.of(POULET, new BigDecimal("0.6"), RIZ, new BigDecimal("0.2"), SAUTE, new BigDecimal("0.2"));

        // Act
        Map<RecetteId, BigDecimal> parts = etat.partsDe(List.of(POULET, RIZ, SAUTE), base);

        // Assert
        assertThat(parts.get(POULET)).isEqualByComparingTo("0.375");
        assertThat(parts.get(RIZ)).isEqualByComparingTo("0.125");
        assertThat(parts.get(SAUTE)).isEqualByComparingTo("0.5");
    }

    @Test
    void doitPartagerLeResteEgalementQuandLesPartsDeBaseLibresSontNulles() {
        // Arrange
        EtatSimule etat = new EtatSimule(Map.of(), List.of(), Map.of(), Map.of(SAUTE, new BigDecimal("0.4")));

        // Act
        Map<RecetteId, BigDecimal> parts = etat.partsDe(List.of(POULET, RIZ, SAUTE), Map.of(SAUTE, BigDecimal.ONE));

        // Assert
        assertThat(parts.get(POULET)).isEqualByComparingTo("0.3");
        assertThat(parts.get(RIZ)).isEqualByComparingTo("0.3");
    }

    @Test
    void doitGarderLesPartsDeBaseQuandToutesLesPartsFixeesSontNulles() {
        // Arrange
        EtatSimule etat = new EtatSimule(Map.of(), List.of(), Map.of(), Map.of(POULET, BigDecimal.ZERO, RIZ, BigDecimal.ZERO));

        // Act
        Map<RecetteId, BigDecimal> parts = etat.partsDe(List.of(POULET, RIZ), Map.of(POULET, new BigDecimal("0.7"), RIZ,
                new BigDecimal("0.3")));

        // Assert
        assertThat(parts.get(POULET)).isEqualByComparingTo("0.7");
    }

    @Test
    void doitSimulerLesPortionsSelonLaPopulariteObservee() {
        // Arrange
        DonneesSimulation lues = SimulationFabrique.donnees();
        DonneesSimulation donnees = new DonneesSimulation(lues.cycle(), lues.presences(), lues.mets(), lues.stocks(), lues.pertes(),
                repartition(Map.of(CONFIGURATION, Map.of(PRINCIPAL, new BigDecimal("0.8"), ACCOMPAGNEMENT, new BigDecimal("0.2")))));

        // Act
        ResultatSimulation resultat = new SimulateurScenario().simuler(donnees, new Variations(List.of()));

        // Assert
        assertThat(resultat.reference().portions().get(RIZ)).isEqualByComparingTo("2");
        assertThat(resultat.reference().portions().get(POULET)).isEqualByComparingTo("28");
    }
}
