package ca.vinaitsolution.vinafoodservice.traiteur.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.AnnulerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.ArticleSaisiCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.AvisSaisiCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.BesoinSaisiCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.DeciderDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.DeposerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.ModifierDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.RemplacerParametresTraiteurCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.RetirerAvisCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.ServirDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.RetirerAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.MesDemandesRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.ReferencesTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.DemandeTraiteurServie;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.EtatDemandeTraiteurChange;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CourrielAvis;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.doublure.BancTraiteur;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.JOUR;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.RESIDENT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Avis au résident par courriel consenti, de la saisie à la publication (VF-43, ADR 0171). */
class AvisResidentTraiteurTest {

    private static final String ADRESSE = "resident@exemple.ca";

    private final BancTraiteur banc = new BancTraiteur();

    @Test
    void doitRetenirLAdresseConsentieQuandLeCanalEstActif() {
        // Arrange
        activerLeCanal();

        // Act
        DemandeId id = banc.deposer().traiter(depot(new AvisSaisiCommande(" " + ADRESSE + " ", true)));

        // Assert
        assertThat(banc.demandes.charger(banc.locataire, id).orElseThrow().avis()).contains(new CourrielAvis(ADRESSE));
        assertThat(banc.mesDemandes().traiter(new MesDemandesRequete(banc.locataire, RESIDENT, new Pagination(1, 10))).elements())
                .singleElement().satisfies(vue -> assertThat(vue.demande().courrielAvis()).contains(ADRESSE));
    }

    @Test
    void doitRefuserUneAdresseQuandLeCanalEstInactifAvecLesErreursDuBesoin() {
        // Arrange
        DeposerDemandeCommande commande = new DeposerDemandeCommande(banc.locataire, RESIDENT, Optional.of(banc.residence.valeur()),
                saisie(0), new AvisSaisiCommande(ADRESSE, true));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.deposer().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("personnes", "traiteur.demande.personnes-invalides"),
                        new ErreurChamp("courrielAvis", "traiteur.avis.canal-inactif"));
    }

    @Test
    void doitExigerLeConsentementExplicite() {
        // Arrange
        activerLeCanal();
        DeposerDemandeCommande commande = depot(new AvisSaisiCommande(ADRESSE, false));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.deposer().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("consentementAvis", "traiteur.avis.consentement-requis"));
    }

    @Test
    void doitRemplacerPuisRetirerLAdresseALaModification() {
        // Arrange
        activerLeCanal();
        DemandeId id = banc.deposer().traiter(depot(new AvisSaisiCommande(ADRESSE, true)));
        banc.modifier().traiter(new ModifierDemandeCommande(banc.locataire, RESIDENT, id, saisie(14),
                new AvisSaisiCommande("autre@exemple.ca", true)));
        Optional<CourrielAvis> remplacee = banc.demandes.charger(banc.locataire, id).orElseThrow().avis();

        // Act
        banc.modifier().traiter(new ModifierDemandeCommande(banc.locataire, RESIDENT, id, saisie(15), new AvisSaisiCommande(null,
                false)));

        // Assert
        assertThat(remplacee).contains(new CourrielAvis("autre@exemple.ca"));
        assertThat(banc.demandes.charger(banc.locataire, id).orElseThrow().avis()).isEmpty();
        assertThat(banc.publies).isEmpty();
    }

    @Test
    void doitRetirerLAdresseDUneDemandeAcceptee() {
        // Arrange
        DemandeId id = deposeeAvecAdresse();
        banc.decider().traiter(acceptation(id));

        // Act
        retrait().traiter(new RetirerAvisCommande(banc.locataire, RESIDENT, id));

        // Assert
        assertThat(banc.demandes.charger(banc.locataire, id).orElseThrow().avis()).isEmpty();
    }

    @Test
    void doitTaireAuRetraitLaDemandeDAutrui() {
        // Arrange
        RetirerAvisCommande commande = new RetirerAvisCommande(banc.locataire, new Acteur("voisin"), deposeeAvecAdresse());

        // Act & Assert
        assertThatExceptionOfType(DemandeIntrouvable.class).isThrownBy(() -> retrait().traiter(commande));
    }

    @Test
    void doitRefuserLeRetraitSurUneDemandeFinale() {
        // Arrange
        DemandeId id = deposeeAvecAdresse();
        banc.annuler().traiter(new AnnulerDemandeCommande(banc.locataire, RESIDENT, id));
        RetirerAvisCommande commande = new RetirerAvisCommande(banc.locataire, RESIDENT, id);

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> retrait().traiter(commande));
    }

    @Test
    void doitPublierLaDecisionDuChefDansLUniteDeTravailDeLEcriture() {
        // Arrange
        DemandeId id = deposeeAvecAdresse();
        int unitesAvant = banc.unites.get();

        // Act
        banc.decider().traiter(new DeciderDemandeCommande(banc.locataire, CHEF, id, new DeciderDemandeCommande.Saisie("REFUSER",
                "Cuisine fermée", List.of())));

        // Assert
        assertThat(banc.unites.get()).isEqualTo(unitesAvant + 1);
        assertThat(banc.publies).containsExactly(new EtatDemandeTraiteurChange(banc.locataire, id.valeur(), "REFUSEE",
                Optional.of(ADRESSE)));
        assertThat(banc.demandes.charger(banc.locataire, id).orElseThrow().avis()).isEmpty();
    }

    @Test
    void doitPublierLeServiceEtSonAvisEnUneSeuleUniteDeTravail() {
        // Arrange
        DemandeId id = deposeeAvecAdresse();
        banc.decider().traiter(acceptation(id));
        banc.publies.clear();
        int unitesAvant = banc.unites.get();

        // Act
        banc.servir().traiter(new ServirDemandeCommande(banc.locataire, CHEF, id));

        // Assert
        assertThat(banc.unites.get()).isEqualTo(unitesAvant + 1);
        assertThat(banc.publies).hasSize(2);
        assertThat(banc.publies.getFirst()).isEqualTo(new EtatDemandeTraiteurChange(banc.locataire, id.valeur(), "SERVIE",
                Optional.of(ADRESSE)));
        assertThat(banc.publies.getLast()).isInstanceOf(DemandeTraiteurServie.class);
        assertThat(banc.demandes.charger(banc.locataire, id).orElseThrow().avis()).isEmpty();
    }

    @Test
    void doitAnnoncerLeCanalAuxReferencesDuResident() {
        // Arrange
        boolean avant = banc.references().traiter(new ReferencesTraiteurRequete(banc.locataire)).avisCourrielResident();
        activerLeCanal();

        // Act
        boolean apres = banc.references().traiter(new ReferencesTraiteurRequete(banc.locataire)).avisCourrielResident();

        // Assert
        assertThat(avant).isFalse();
        assertThat(apres).isTrue();
    }

    private void activerLeCanal() {
        banc.parametrer().traiter(new RemplacerParametresTraiteurCommande(banc.locataire, VersionAgregat.INITIALE, 72, true, CHEF));
    }

    private DemandeId deposeeAvecAdresse() {
        activerLeCanal();
        return banc.deposer().traiter(depot(new AvisSaisiCommande(ADRESSE, true)));
    }

    private RetirerAvisGestionnaire retrait() {
        return new RetirerAvisGestionnaire(banc.demandes);
    }

    private DeciderDemandeCommande acceptation(DemandeId id) {
        return new DeciderDemandeCommande(banc.locataire, CHEF, id, new DeciderDemandeCommande.Saisie("ACCEPTER", null,
                List.of(new ArticleSaisiCommande("METS", banc.pouding, new BigDecimal("12")))));
    }

    private DeposerDemandeCommande depot(AvisSaisiCommande avis) {
        return new DeposerDemandeCommande(banc.locataire, RESIDENT, Optional.of(banc.residence.valeur()), saisie(12), avis);
    }

    private BesoinSaisiCommande saisie(int personnes) {
        return new BesoinSaisiCommande(Optional.of(banc.buffet), new BesoinSaisiCommande.Moment(Optional.of(JOUR),
                Optional.of(LocalTime.NOON)), personnes, new BesoinSaisiCommande.Textes("Salle commune", null, null));
    }
}
