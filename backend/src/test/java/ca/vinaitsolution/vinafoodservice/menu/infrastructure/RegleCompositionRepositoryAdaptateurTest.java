package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReglesLecture;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.RegleComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PlafondReglesAtteint;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.RegleCompositionRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.RegleCompositionRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/** Règles de composition contre PostgreSQL (RLS forcée), même contrat que la doublure ; plafond tenu sous créations simultanées. */
class RegleCompositionRepositoryAdaptateurTest extends IntegrationPostgres implements RegleCompositionRepositoryContrat {

    @Autowired
    private RegleCompositionRepository regles;

    @Autowired
    private ReglesLecture lecture;

    @Override
    public RegleCompositionRepository regles() {
        return regles;
    }

    @Override
    public ReglesLecture lecture() {
        return lecture;
    }

    @Test
    void doitTenirLePlafondQuandDeuxCreationsSimultaneesVisentLaDernierePlace() throws Exception {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        IntStream.range(0, RegleComposition.PLAFOND - 1).forEach(rang -> regles.ajouter(regle(locataire)));
        CountDownLatch depart = new CountDownLatch(1);

        // Act
        List<Boolean> ajoutees = creerEnMemeTemps(locataire, depart);

        // Assert
        assertThat(ajoutees).containsExactlyInAnyOrder(true, false);
        assertThat(lecture.regles(locataire)).hasSize(RegleComposition.PLAFOND);
    }

    /** Deux créations lancées au même signal ; vrai pour une règle ajoutée, faux pour un refus du plafond. */
    private List<Boolean> creerEnMemeTemps(LocataireId locataire, CountDownLatch depart) {
        try (ExecutorService executeur = Executors.newFixedThreadPool(2)) {
            List<CompletableFuture<Boolean>> creations = IntStream.range(0, 2)
                    .mapToObj(rang -> CompletableFuture.supplyAsync(() -> creer(locataire, depart), executeur)).toList();
            depart.countDown();
            return creations.stream().map(CompletableFuture::join).toList();
        }
    }

    private boolean creer(LocataireId locataire, CountDownLatch depart) {
        attendre(depart);
        try {
            regles.ajouter(regle(locataire));
            return true;
        } catch (PlafondReglesAtteint refus) {
            return false;
        }
    }

    private static RegleComposition regle(LocataireId locataire) {
        return RegleComposition.creer(new RegleId(UUID.randomUUID()), locataire, new RegleComposition.Definition(
                new CodeStrategie("repetition"), CompositionFabrique.seuil(Optional.of(3)), Severite.AVERTISSEMENT, true),
                new Acte(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT));
    }

    private static void attendre(CountDownLatch depart) {
        try {
            depart.await();
        } catch (InterruptedException interruption) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(interruption);
        }
    }
}
