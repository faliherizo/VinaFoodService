package ca.vinaitsolution.vinafoodservice.finance.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.adaptateur.StockageBinairesFichiersAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.adaptateur.StockageBinairesObjetAdaptateur;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.PurgerPiecesJointesTenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ReprendreImputationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.port.StockagePiecesJointes;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ImputationsEnEchecMemoire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.PieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.evenement.PiecesJointesLocataireEffaceEcouteur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.planification.adaptateur.RepriseImputationsPlanifieeAdaptateur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.proprietes.ProprietesPiecesJointes;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.proprietes.ProprietesRepriseImputations;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.evenement.LocataireEfface;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Passage planifié de la file de reprise, réglages et câblage du stockage des pièces jointes (VF-41, ADR 0169). */
class RepriseEtPiecesJointesConfigurationTest {

    private static final String DEFAILLANT = "00000000-0000-0000-0000-000000000042";

    @Test
    void doitServirChaqueTenantActifDeToutesLesPagesSansQuUnEchecArreteLesSuivants() {
        // Arrange
        List<String> premiers = IntStream.range(0, Pagination.TAILLE_MAXIMALE).mapToObj(rang -> UUID.randomUUID().toString()).toList();
        List<String> pages = new ArrayList<>();
        List<LocataireId> servis = new ArrayList<>();
        RepriseImputationsPlanifieeAdaptateur reprise = new RepriseImputationsPlanifieeAdaptateur(pagination -> {
            pages.add(pagination.page() + "/" + pagination.taille());
            List<String> elements = pagination.page() == 1 ? premiers : List.of(DEFAILLANT, premiers.getFirst());
            return new Page<>(elements, pagination.page(), pagination.taille(), Pagination.TAILLE_MAXIMALE + 2L);
        }, locataire -> servis.add(Optional.of(locataire).filter(servi -> !servi.valeur().toString().equals(DEFAILLANT))
                .orElseThrow(() -> new IllegalStateException("panne"))));

        // Act
        reprise.servir();

        // Assert
        assertThat(pages).containsExactly("1/100", "2/100");
        assertThat(servis).hasSize(Pagination.TAILLE_MAXIMALE + 1)
                .noneMatch(locataire -> locataire.valeur().toString().equals(DEFAILLANT));
    }

    @Test
    void doitPlanifierLePassageAIntervalleFixeEtRamenerUnIntervalleAbsentOuNulALaMinute() {
        // Arrange
        ImputationsEnEchecMemoire file = new ImputationsEnEchecMemoire();
        ReprendreImputationsGestionnaire gestionnaire = new ReprendreImputationsGestionnaire(file, commande -> { },
                new HorlogeReglable(Instant.parse("2026-12-15T14:00:00Z")));
        ScheduledTaskRegistrar registre = new ScheduledTaskRegistrar();
        ConfigurationPlanificationReprise configuration = new ConfigurationPlanificationReprise(
                pagination -> new Page<>(List.of(), 1, pagination.taille(), 0), gestionnaire,
                new ProprietesRepriseImputations(true, Duration.ofSeconds(30)));

        // Act
        configuration.configureTasks(registre);

        // Assert
        assertThat(registre.getFixedDelayTaskList()).singleElement()
                .satisfies(tache -> assertThat(tache.getIntervalDuration()).isEqualTo(Duration.ofSeconds(30)));
        assertThat(List.of(new ProprietesRepriseImputations(true, null), new ProprietesRepriseImputations(true, Duration.ZERO),
                new ProprietesRepriseImputations(false, Duration.ofSeconds(-1)))).extracting(ProprietesRepriseImputations::intervalle)
                .containsOnly(Duration.ofMinutes(1));
    }

    @Test
    void doitRetenirLeStockageConfigureEtExigerUnSeauPourLeStockageObjet() {
        // Arrange
        ProprietesPiecesJointes.Objet seau = new ProprietesPiecesJointes.Objet("pieces", "ca-central-1", "http://localhost:9000");
        ProprietesPiecesJointes.Objet aws = new ProprietesPiecesJointes.Objet("pieces", "ca-central-1", " ");

        List<ProprietesPiecesJointes> reglages = List.of(new ProprietesPiecesJointes(ProprietesPiecesJointes.Stockage.FICHIERS,
                Path.of("target", "pieces-essai"), null), new ProprietesPiecesJointes(ProprietesPiecesJointes.Stockage.OBJET, null, seau));

        // Act
        List<?> stockages = reglages.stream().map(ConfigurationPiecesJointes::binaires).toList();

        // Assert
        assertThat(stockages).hasExactlyElementsOfTypes(StockageBinairesFichiersAdaptateur.class, StockageBinairesObjetAdaptateur.class);
        assertThat(seau.pointAccesDeclare()).isPresent();
        assertThat(aws.pointAccesDeclare()).isEmpty();
        assertThat(new ProprietesPiecesJointes.Objet("pieces", "ca-central-1", null).pointAccesDeclare()).isEmpty();
        assertThat(ConfigurationPiecesJointes.clientS3(aws).serviceName()).isEqualTo("s3");
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesPiecesJointes(ProprietesPiecesJointes.Stockage.OBJET, null, null));
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesPiecesJointes(ProprietesPiecesJointes.Stockage.OBJET, null,
                new ProprietesPiecesJointes.Objet(null, "ca-central-1", null)));
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesPiecesJointes(ProprietesPiecesJointes.Stockage.OBJET, null,
                new ProprietesPiecesJointes.Objet(" ", "ca-central-1", null)));
    }

    @Test
    void doitRetirerLesPiecesJointesDuTenantDetruit() {
        // Arrange
        List<LocataireId> purges = new ArrayList<>();
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PiecesJointesLocataireEffaceEcouteur ecouteur = new PiecesJointesLocataireEffaceEcouteur(
                new PurgerPiecesJointesTenantGestionnaire(new StockagePiecesJointes() {
                    @Override
                    public void deposer(PieceJointe piece, byte[] octets) {
                        throw new UnsupportedOperationException();
                    }

                    @Override
                    public Optional<byte[]> lire(PieceJointe piece) {
                        return Optional.empty();
                    }

                    @Override
                    public void retirerTout(LocataireId cible) {
                        purges.add(cible);
                    }
                }));

        // Act
        ecouteur.purger(new LocataireEfface(locataire));

        // Assert
        assertThat(purges).containsExactly(locataire);
    }
}
