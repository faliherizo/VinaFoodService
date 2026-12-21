package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsServiceLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.CoutService;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ImputationTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ParametresTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.CoutsServiceRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ImputationTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ParametresTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CategorieImputation;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DelaiMinimal;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.EtatDemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.ForfaitParPersonne;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TypeTraiteurId;
import ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static ca.vinaitsolution.vinafoodservice.support.DeuxTransactions.simultanees;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.MAINTENANT;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.RESIDENT;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.texte;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Garanties du traiteur sous concurrence (VF-70) : une décision et une annulation simultanées ne s'écrasent pas, un service n'est imputé
 * qu'une fois, les paramètres s'écrivent sur la version lue.
 */
class ConcurrenceTraiteurPostgresTest extends IntegrationPostgres {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private DemandeTraiteurRepository demandes;
    @Autowired
    private ParametresTraiteurRepository parametres;
    @Autowired
    private ImputationTraiteurRepository imputations;
    @Autowired
    private CoutsServiceRepository couts;
    @Autowired
    private CoutsServiceLecture lectureCouts;
    @Autowired
    private TransactionTemplate transaction;

    @Test
    void doitRefuserLAnnulationSimultaneeAUneDecision() {
        // Arrange
        DemandeTraiteur deposee = deposee();
        DemandeTraiteur parLeChef = charger(deposee);
        DemandeTraiteur parLeResident = charger(deposee);
        parLeChef.accepter(TraiteurFabrique.acceptation(), CHEF, MAINTENANT, Optional.of(texte("Entendu")));
        parLeResident.annuler(MAINTENANT);

        // Act
        CompletableFuture<Boolean> annulation = simultanees(transaction, () -> demandes.enregistrer(parLeChef), () -> {
            demandes.enregistrer(parLeResident);
            return true;
        });

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(annulation::join).havingCause()
                .isInstanceOfSatisfying(ModificationConcurrente.class, refus -> assertThat(refus.sujetAuteur()).contains(CHEF.sujet()));
        DemandeTraiteur relue = charger(deposee);
        assertThat(relue.etat()).isEqualTo(EtatDemandeTraiteur.ACCEPTEE);
        assertThat(relue.etapes()).hasSize(2);
    }

    @Test
    void doitNImputerUnServiceQuUneFoisMalgreDeuxChiffragesSimultanes() {
        // Arrange
        DemandeTraiteur servie = servie();
        CoutService premier = cout(servie, "18.4");
        CoutService second = cout(servie, "99");

        // Act
        CompletableFuture<Boolean> consigne = simultanees(transaction, () -> couts.consigner(premier), () -> couts.consigner(second));

        // Assert
        assertThat(consigne.join()).isFalse();
        assertThat(lectureCouts.du(locataire, servie.identite().id()).orElseThrow().montants())
                .hasValueSatisfying(montants -> assertThat(montants.valeurSorties()).isEqualByComparingTo("18.4"));
    }

    @Test
    void doitRefuserLaSecondeDeDeuxPremieresEcrituresDesParametres() {
        // Act
        CompletableFuture<Boolean> seconde = simultanees(transaction, () -> fixerDelai(CHEF), () -> fixerDelai(RESIDENT));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(seconde::join).havingCause()
                .isInstanceOfSatisfying(ModificationConcurrente.class, refus -> assertThat(refus.sujetAuteur()).contains(CHEF.sujet()));
    }

    @Test
    void doitRefuserLaSecondeDeDeuxPremieresEcrituresDeLImputation() {
        // Act
        CompletableFuture<Boolean> seconde = simultanees(transaction, () -> imputer(CHEF, "3"), () -> imputer(RESIDENT, "7"));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(seconde::join).havingCause()
                .isInstanceOfSatisfying(ModificationConcurrente.class, refus -> assertThat(refus.sujetAuteur()).contains(CHEF.sujet()));
        assertThat(imputations.charger(locataire).orElseThrow().reglages().forfaits()).extracting(ForfaitParPersonne::montant)
                .containsExactly(new BigDecimal("3.00"));
    }

    /** Le service est servi, puis son coût consigné, dans une même transaction : la demande écrite est visible du coût. */
    @Test
    void doitConsignerLeCoutDansLaTransactionQuiEcritLaDemande() {
        // Arrange
        DemandeTraiteur demande = TraiteurFabrique.demande(locataire, new SiteId(UUID.randomUUID()));
        demande.accepter(TraiteurFabrique.acceptation(), CHEF, MAINTENANT, Optional.empty());
        demande.servir(CHEF, MAINTENANT);

        // Act
        Boolean consigne = transaction.execute(statut -> {
            demandes.enregistrer(demande);
            return couts.consigner(cout(demande, "5"));
        });

        // Assert
        assertThat(consigne).isTrue();
        assertThat(charger(demande).etapes()).hasSize(3);
    }

    private DemandeTraiteur deposee() {
        DemandeTraiteur demande = TraiteurFabrique.demande(locataire, new SiteId(UUID.randomUUID()));
        demandes.enregistrer(demande);
        return demande;
    }

    private DemandeTraiteur servie() {
        DemandeTraiteur demande = charger(deposee());
        demande.accepter(TraiteurFabrique.acceptation(), CHEF, MAINTENANT, Optional.empty());
        demande.servir(CHEF, MAINTENANT);
        demandes.enregistrer(demande);
        return demande;
    }

    private DemandeTraiteur charger(DemandeTraiteur demande) {
        return demandes.charger(locataire, demande.identite().id()).orElseThrow();
    }

    private static CoutService cout(DemandeTraiteur demande, String sorties) {
        return CoutService.etablir(demande, new BigDecimal(sorties), new ImputationTraiteur.Reglages(CategorieImputation.CONSOMMATION,
                List.of()), MAINTENANT);
    }

    private boolean fixerDelai(Acteur auteur) {
        ParametresTraiteur premiers = ParametresTraiteur.parDefaut(locataire);
        premiers.remplacer(new ParametresTraiteur.Reglages(new DelaiMinimal(48), false), premiere(auteur));
        parametres.enregistrer(premiers, VersionAgregat.INITIALE);
        return true;
    }

    private boolean imputer(Acteur auteur, String forfait) {
        ImputationTraiteur premiere = ImputationTraiteur.parDefaut(locataire);
        premiere.remplacer(new ImputationTraiteur.Reglages(CategorieImputation.ENGAGEMENT, List.of(new ForfaitParPersonne(
                new TypeTraiteurId(UUID.randomUUID()), new BigDecimal(forfait)))), premiere(auteur));
        imputations.enregistrer(premiere, VersionAgregat.INITIALE);
        return true;
    }

    private static Modification premiere(Acteur auteur) {
        return new Modification(VersionAgregat.INITIALE, auteur, MAINTENANT);
    }
}
