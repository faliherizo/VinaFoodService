package ca.vinaitsolution.vinafoodservice.finance.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ConsignerImputationEnEchecCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImputerFaitBudgetaireCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ConsignerImputationEnEchecGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ReprendreImputationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ImputationsEnEchecMemoire;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.proprietes.ProprietesRepriseImputations;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** La tâche planifiée rejoue les imputations dues des tenants actifs, et d'eux seuls (VF-41, ADR 0169). */
class PlanificationRepriseImputationsTest {

    private final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-12-15T14:00:00Z"));
    private final ImputationsEnEchecMemoire file = new ImputationsEnEchecMemoire();
    private final List<ImputerFaitBudgetaireCommande> rejouees = new ArrayList<>();

    private FaitBudgetaire consigner(LocataireId locataire) {
        FaitBudgetaire fait = new FaitBudgetaire.Achat(UUID.randomUUID(), SourceEcriture.RECEPTION, UUID.randomUUID(), Optional.empty());
        new ConsignerImputationEnEchecGestionnaire(file, horloge, UUID::randomUUID)
                .traiter(new ConsignerImputationEnEchecCommande(locataire, fait, "PessimisticLockException"));
        return fait;
    }

    @Test
    void doitReprendreLesImputationsDuesDesSeulsTenantsActifs() {
        // Arrange
        LocataireId actif = new LocataireId(UUID.randomUUID());
        FaitBudgetaire du = consigner(actif);
        consigner(new LocataireId(UUID.randomUUID()));
        horloge.avancer(Duration.ofMinutes(1));
        ScheduledTaskRegistrar registre = new ScheduledTaskRegistrar();
        new ConfigurationPlanificationReprise(pagination -> new Page<>(List.of(actif.valeur().toString()), 1, Pagination.TAILLE_MAXIMALE, 1),
                new ReprendreImputationsGestionnaire(file, rejouees::add, horloge),
                new ProprietesRepriseImputations(true, Duration.ofSeconds(30))).configureTasks(registre);

        // Act
        registre.getFixedDelayTaskList().getFirst().getRunnable().run();

        // Assert
        assertThat(rejouees).containsExactly(new ImputerFaitBudgetaireCommande(actif, du));
    }
}
