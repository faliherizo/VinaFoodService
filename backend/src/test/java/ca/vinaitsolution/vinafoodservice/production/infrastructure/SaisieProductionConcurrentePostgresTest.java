package ca.vinaitsolution.vinafoodservice.production.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Production;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Repas;
import ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Deux premières saisies simultanées du même mets (ADR 0102) : la seconde attend puis corrige, sans violation d'unicité. */
class SaisieProductionConcurrentePostgresTest extends IntegrationPostgres {

    private static final int DELAI_SECONDES = 20;

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private ProductionRepository productions;

    @Test
    void doitCorrigerLaPremiereSaisieQuandUneAutreLaCroise() {
        // Arrange
        Repas repas = ProductionFabrique.repas(ProductionFabrique.site(), ProductionFabrique.typeRepas());
        RecetteId recette = ProductionFabrique.recette();
        Production tablette = ProductionFabrique.production(locataire, repas, recette, ProductionFabrique.quantites("60", null, null));
        Production poste = ProductionFabrique.production(locataire, repas, recette, ProductionFabrique.quantites("60", "58", "50"));

        // Act
        pendant(() -> productions.enregistrer(tablette), () -> {
            productions.enregistrer(poste);
            return true;
        });

        // Assert
        assertThat(productions.duJour(locataire, repas.site(), repas.jour())).singleElement().satisfies(relue -> {
            assertThat(relue.id()).isEqualTo(tablette.id());
            assertThat(relue.quantites()).isEqualTo(poste.quantites());
        });
    }

    /** Écrit en premier, lance la seconde écriture ailleurs, constate qu'elle attend la validation de la première, puis rend son issue. */
    private <T> T pendant(Runnable premiere, Supplier<T> seconde) {
        CompletableFuture<T> ailleurs = transaction.execute(statut -> {
            premiere.run();
            CompletableFuture<T> autreInstance = CompletableFuture.supplyAsync(seconde);
            assertThatExceptionOfType(TimeoutException.class).isThrownBy(() -> autreInstance.get(500, TimeUnit.MILLISECONDS));
            return autreInstance;
        });
        return ailleurs.orTimeout(DELAI_SECONDES, TimeUnit.SECONDS).join();
    }
}
