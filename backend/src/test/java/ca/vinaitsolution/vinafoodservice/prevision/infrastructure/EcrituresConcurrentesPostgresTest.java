package ca.vinaitsolution.vinafoodservice.prevision.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPrevisionRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.PresenceReelleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NombrePresences;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PrevisionFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Deux premières écritures simultanées : une présence se corrige (ADR 0102), un réglage est refusé en nommant l'auteur (ADR 0040). */
class EcrituresConcurrentesPostgresTest extends IntegrationPostgres {

    private static final int DELAI_SECONDES = 20;

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private PresenceReelleRepository presences;

    @Autowired
    private ParametresPrevisionRepository parametres;

    @Test
    void doitCorrigerLaPresenceQuandDeuxPremieresSaisiesSeCroisent() {
        // Arrange
        PresenceReelle.Repas diner = new PresenceReelle.Repas(PrevisionFabrique.site(), LocalDate.parse("2026-11-10"),
                new TypeRepasId(UUID.randomUUID()));
        PresenceReelle tablette = PrevisionFabrique.presence(locataire, diner, 140);
        PresenceReelle poste = PrevisionFabrique.presence(locataire, diner, 152);

        // Act
        pendant(() -> presences.enregistrer(tablette), () -> {
            presences.enregistrer(poste);
            return true;
        });

        // Assert
        assertThat(presences.duRepas(locataire, diner)).hasValueSatisfying(relue -> {
            assertThat(relue.id()).isEqualTo(tablette.id());
            assertThat(relue.nombre()).isEqualTo(new NombrePresences(152));
        });
    }

    @Test
    void doitRefuserLaSecondePremiereEcritureDUnReglageEnNommantLAuteurDeLaPremiere() {
        // Act & Assert
        assertThatExceptionOfType(CompletionException.class)
                .isThrownBy(() -> pendant(() -> parametres.enregistrer(premiers(), VersionAgregat.INITIALE), () -> {
                    parametres.enregistrer(premiers(), VersionAgregat.INITIALE);
                    return true;
                })).havingCause().isInstanceOfSatisfying(ModificationConcurrente.class,
                        conflit -> assertThat(conflit.sujetAuteur()).contains(PrevisionFabrique.AUTEUR.sujet()));
    }

    private ParametresPrevision premiers() {
        ParametresPrevision premiers = ParametresPrevision.parDefaut(locataire);
        premiers.remplacer(premiers.reglage(), new Modification(VersionAgregat.INITIALE, PrevisionFabrique.AUTEUR,
                Instant.parse("2026-11-10T15:00:00Z")));
        return premiers;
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
