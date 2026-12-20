package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ValorisationInventairePilotage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du port {@link ValorisationInventairePilotage}, exécuté contre la doublure mémoire et contre PostgreSQL (LSP, VF-51). */
public interface ValorisationInventairePilotageContrat {

    Instant DEBUT = Instant.parse("2026-11-01T04:00:00Z");
    Instant FIN = Instant.parse("2026-12-01T05:00:00Z");

    /** Mouvement d'inventaire valorisé : site, nature, valeur signée (négative pour une sortie) et instant. */
    record Mouvement(UUID site, String nature, BigDecimal valeur, Instant survenuLe) {
    }

    ValorisationInventairePilotage valorisation();

    LocataireId tenant();

    void inscrire(LocataireId locataire, Mouvement mouvement);

    @Test
    default void doitSommerLesValeursAnterieuresALInstantParSite() {
        // Arrange
        LocataireId locataire = tenant();
        UUID camp = UUID.randomUUID();
        UUID cafeteria = UUID.randomUUID();
        inscrire(locataire, new Mouvement(camp, "ENTREE", new BigDecimal("100"), DEBUT.minusSeconds(60)));
        inscrire(locataire, new Mouvement(camp, "SORTIE_PRODUCTION", new BigDecimal("-30"), DEBUT.plusSeconds(60)));
        inscrire(locataire, new Mouvement(camp, "ENTREE", new BigDecimal("50"), FIN));
        inscrire(locataire, new Mouvement(cafeteria, "ENTREE", new BigDecimal("12.5"), DEBUT));
        inscrire(tenant(), new Mouvement(camp, "ENTREE", new BigDecimal("999"), DEBUT));

        // Act
        Map<UUID, BigDecimal> valeurs = valorisation().valeurs(locataire, Set.of(camp, cafeteria, UUID.randomUUID()), FIN);

        // Assert
        assertThat(valeurs).containsOnlyKeys(camp, cafeteria);
        assertThat(valeurs.get(camp)).isEqualByComparingTo("70");
        assertThat(valeurs.get(cafeteria)).isEqualByComparingTo("12.5");
        assertThat(valorisation().valeurs(locataire, Set.of(), FIN)).isEmpty();
    }

    @Test
    default void doitValoriserLesSortiesDeProductionEtLesPertesDeLaFenetre() {
        // Arrange
        LocataireId locataire = tenant();
        UUID camp = UUID.randomUUID();
        inscrire(locataire, new Mouvement(camp, "ENTREE", new BigDecimal("500"), DEBUT));
        inscrire(locataire, new Mouvement(camp, "SORTIE_PRODUCTION", new BigDecimal("-40"), DEBUT));
        inscrire(locataire, new Mouvement(camp, "PERTE", new BigDecimal("-5.25"), FIN.minusSeconds(1)));
        inscrire(locataire, new Mouvement(camp, "SORTIE_TRAITEUR", new BigDecimal("-60"), DEBUT.plusSeconds(10)));
        inscrire(locataire, new Mouvement(camp, "SORTIE_PRODUCTION", new BigDecimal("-7"), FIN));
        inscrire(locataire, new Mouvement(camp, "SORTIE_PRODUCTION", new BigDecimal("-8"), DEBUT.minusSeconds(1)));

        // Act
        Map<UUID, BigDecimal> consommees = valorisation().consommations(locataire, new CriteresSaisiesPilotage(Set.of(camp), DEBUT, FIN));

        // Assert
        assertThat(consommees).containsOnlyKeys(camp);
        assertThat(consommees.get(camp)).isEqualByComparingTo("45.25");
        assertThat(valorisation().consommations(locataire, new CriteresSaisiesPilotage(Set.of(), DEBUT, FIN))).isEmpty();
    }
}
