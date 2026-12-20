package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ConsignerImputationEnEchecCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImputerAchatCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImputerFaitBudgetaireCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.InscrireEcrituresCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RelancerImputationCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ReprendreImputationsCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ConsignerImputationEnEchecGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImputerAchatGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImputerFaitBudgetaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.InscrireEcrituresGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.RelancerImputationGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ReprendreImputationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerImputationsEnEchecRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerImputationsEnEchecGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ImputationEnEchecVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ImputationEnEchec;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ImputationEnEchecIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ImputationNonRelancable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatReprise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ImputationEnEchecId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ImputationsEnEchecMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Reprise des imputations en échec (VF-41, EF-51 ; ADR 0169) : consignation, passage qui rejoue les essais dus et clôt ou reprogramme,
 * relance d'une imputation abandonnée, liste filtrée, et aiguillage d'un fait vers l'imputation des achats ou des écritures.
 */
class RepriseImputationsTest {

    private final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-12-15T14:00:00Z"));
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ImputationsEnEchecMemoire file = new ImputationsEnEchecMemoire();
    private final List<ImputerFaitBudgetaireCommande> rejouees = new ArrayList<>();
    private boolean enPanne;
    private final ReprendreImputationsGestionnaire reprise = new ReprendreImputationsGestionnaire(file, commande -> {
        rejouees.add(commande);
        if (enPanne) {
            throw new IllegalStateException("toujours en panne");
        }
    }, horloge);
    private final FaitBudgetaire fait = new FaitBudgetaire.Achat(UUID.randomUUID(), SourceEcriture.RECEPTION, UUID.randomUUID(),
            Optional.empty());

    private ImputationEnEchecId consigner() {
        new ConsignerImputationEnEchecGestionnaire(file, horloge, UUID::randomUUID)
                .traiter(new ConsignerImputationEnEchecCommande(locataire, fait, "PessimisticLockException"));
        return new ImputationEnEchecId(file.imputations(locataire, Optional.empty(), new Pagination(1, 1)).elements().getFirst().id());
    }

    private ImputationEnEchec relue(ImputationEnEchecId id) {
        return file.charger(locataire, id).orElseThrow();
    }

    @Test
    void doitRejouerUnEssaiDuEtClorreLaReprise() {
        // Arrange
        ImputationEnEchecId id = consigner();
        reprise.traiter(new ReprendreImputationsCommande(locataire));
        horloge.avancer(Duration.ofMinutes(1));

        // Act
        reprise.traiter(new ReprendreImputationsCommande(locataire));

        // Assert
        assertThat(rejouees).containsExactly(new ImputerFaitBudgetaireCommande(locataire, fait));
        assertThat(relue(id).suivi().etat()).isEqualTo(EtatReprise.REPRISE);
        assertThat(relue(id).suivi().repriseLe()).contains(horloge.maintenant());
    }

    @Test
    void doitReprogrammerPuisAbandonnerAuDernierEchecEtRelancer() {
        // Arrange
        ImputationEnEchecId id = consigner();
        enPanne = true;
        Runnable passage = () -> {
            horloge.avancer(Duration.ofMinutes(16));
            reprise.traiter(new ReprendreImputationsCommande(locataire));
        };

        // Act
        Stream.generate(() -> passage).limit(5).forEach(Runnable::run);

        // Assert
        assertThat(relue(id).suivi()).isEqualTo(new ImputationEnEchec.Suivi(EtatReprise.ABANDONNEE, 6, Optional.empty(),
                "IllegalStateException", Optional.empty()));
        RelancerImputationGestionnaire relance = new RelancerImputationGestionnaire(file, horloge);
        relance.traiter(new RelancerImputationCommande(locataire, id.valeur()));
        assertThat(relue(id).suivi().etat()).isEqualTo(EtatReprise.EN_ATTENTE);
        assertThat(relue(id).suivi().prochainEssai()).contains(horloge.maintenant());
        assertThatThrownBy(() -> relance.traiter(new RelancerImputationCommande(locataire, id.valeur())))
                .isInstanceOf(ImputationNonRelancable.class);
        assertThatThrownBy(() -> relance.traiter(new RelancerImputationCommande(new LocataireId(UUID.randomUUID()), id.valeur())))
                .isInstanceOf(ImputationEnEchecIntrouvable.class);
    }

    @Test
    void doitListerLaFileParEtatEtNommerUnEtatInconnu() {
        // Arrange
        consigner();
        ListerImputationsEnEchecGestionnaire liste = new ListerImputationsEnEchecGestionnaire(file);

        // Act
        List<ImputationEnEchecVue> attente = liste.traiter(new ListerImputationsEnEchecRequete(locataire, Optional.of("EN_ATTENTE"),
                new Pagination(1, 20))).elements();

        // Assert
        assertThat(attente).singleElement().satisfies(vue -> assertThat(vue.suivi().dernierCode()).isEqualTo("PessimisticLockException"));
        assertThat(liste.traiter(new ListerImputationsEnEchecRequete(locataire, Optional.empty(), new Pagination(1, 20))).total())
                .isEqualTo(1);
        assertThat(liste.traiter(new ListerImputationsEnEchecRequete(locataire, Optional.of("REPRISE"), new Pagination(1, 20))).total())
                .isZero();
        assertThatThrownBy(() -> liste.traiter(new ListerImputationsEnEchecRequete(locataire, Optional.of("OUVERTE"),
                new Pagination(1, 20)))).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitAiguillerUnFaitDAchatOuDEcrituresVersSonImputation() {
        // Arrange
        List<ImputerAchatCommande> achats = new ArrayList<>();
        List<InscrireEcrituresCommande> ecritures = new ArrayList<>();
        ImputerFaitBudgetaireGestionnaire aiguillage = new ImputerFaitBudgetaireGestionnaire(
                new ImputerAchatGestionnaire(null, null, null) {
                    @Override
                    public void traiter(ImputerAchatCommande commande) {
                        achats.add(commande);
                    }
                }, new InscrireEcrituresGestionnaire(null, null, null, null) {
                    @Override
                    public void traiter(InscrireEcrituresCommande commande) {
                        ecritures.add(commande);
                    }
                });
        UUID commande = UUID.randomUUID();
        UUID facture = UUID.randomUUID();
        UUID site = UUID.randomUUID();
        UUID demande = UUID.randomUUID();
        LocalDate jour = LocalDate.of(2026, 12, 14);
        List<FaitBudgetaire> faits = List.of(new FaitBudgetaire.Achat(commande, SourceEcriture.FACTURE, facture,
                Optional.of(new FaitBudgetaire.Piece("F-1", jour))), new FaitBudgetaire.Ecritures(SourceEcriture.DEMANDE, demande,
                new FaitBudgetaire.Reference("CR-1", jour, "CAD"), List.of(new FaitBudgetaire.Ligne(site, NatureEcriture.AJUSTEMENT,
                new BigDecimal("-4.00")))));

        // Act
        faits.forEach(aImputer -> aiguillage.traiter(new ImputerFaitBudgetaireCommande(locataire, aImputer)));

        // Assert
        assertThat(achats).containsExactly(new ImputerAchatCommande(locataire, commande, new ImputerAchatCommande.Fait(
                SourceEcriture.FACTURE, facture, Optional.of(new ImputerAchatCommande.Piece("F-1", jour)))));
        assertThat(ecritures).containsExactly(new InscrireEcrituresCommande(locataire, new InscrireEcrituresCommande.Fait(
                SourceEcriture.DEMANDE, demande, "CR-1", jour, "CAD"), List.of(new InscrireEcrituresCommande.Ligne(site,
                NatureEcriture.AJUSTEMENT, new BigDecimal("-4.00")))));
        assertThatNullPointerException().isThrownBy(() -> new ImputerFaitBudgetaireCommande(null, fait));
        assertThatNullPointerException().isThrownBy(() -> new ImputerFaitBudgetaireCommande(locataire, null));
        assertThatNullPointerException().isThrownBy(() -> new ConsignerImputationEnEchecCommande(null, fait, "c"));
        assertThatNullPointerException().isThrownBy(() -> new ConsignerImputationEnEchecCommande(locataire, null, "c"));
        assertThatNullPointerException().isThrownBy(() -> new ConsignerImputationEnEchecCommande(locataire, fait, null));
        assertThatNullPointerException().isThrownBy(() -> new ImputerFaitBudgetaireGestionnaire(null, null));
    }
}
