package ca.vinaitsolution.vinafoodservice.approvisionnement.application;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.AnnulerCommandeCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ConfirmerCommandeCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ConsignerSortEnvoiCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.EtablirAvenantCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.RenvoyerBonCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.AnnulerCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.ConfirmerCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.ConsignerSortEnvoiGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.EtablirAvenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.RenvoyerBonGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.ServicesCycle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.AvenantEtabliVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CanalFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.AvenantEmis;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeRenvoye;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.CommandeAnnulee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CanalEnvoi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CanalFournisseurMemoire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ReceptionFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ReceptionRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Gestionnaires du cycle de vie des commandes (VF-92, ADR 0206) sur les doublures : portée vérifiée d'abord, lignes d'avenant
 * validées, événements annoncés seulement quand le bon avait été émis, renvoi sur les seuls canaux en échec, sort des envois.
 */
class CycleCommandeGestionnairesTest {

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur AUCUN_SITE = permission -> Optional.of(Set.of());
    private static final Acteur VALIDEUR = new Acteur("valideur-essai");
    private static final Instant MAINTENANT = Instant.parse("2026-12-06T09:00:00Z");
    private static final UUID FAIT = UUID.randomUUID();

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final CommandeRepositoryMemoire commandes = new CommandeRepositoryMemoire();
    private final ReceptionRepositoryMemoire receptions = new ReceptionRepositoryMemoire();
    private final CanalFournisseurMemoire canaux = new CanalFournisseurMemoire();
    private final List<EvenementDomaine> publies = new ArrayList<>();
    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final ServicesCycle services = new ServicesCycle(horloge, () -> FAIT, new UniteImmediate(),
            new ServicesCycle.Diffusion(publies::add, canaux));

    private CommandeFournisseur envoyee() {
        CommandeFournisseur commande = new ReceptionFabrique().envoyee(locataire);
        commandes.ajouter(commande);
        return commande;
    }

    private CommandeFournisseur brouillon() {
        CommandeFournisseur commande = new CommandeFabrique().commande(locataire);
        commandes.ajouter(commande);
        return commande;
    }

    private void canalAuCourriel(CommandeFournisseur commande) {
        canaux.enregistrer(CanalFournisseur.regler(locataire, commande.entete().fournisseur(), Optional.of(new AdresseCourriel("commandes@nord.example")),
                ReceptionFabrique.par(0)), VersionAgregat.INITIALE);
    }

    private AccesCommandes acces(PorteeUtilisateur portee) {
        return new AccesCommandes(commandes, portee);
    }

    private EtablirAvenantGestionnaire avenants() {
        return new EtablirAvenantGestionnaire(acces(TOUT_LE_TENANT), new EtablirAvenantGestionnaire.Ecriture(receptions, commandes),
                services);
    }

    private static EtablirAvenantCommande.Ligne ligne(UUID denree, String quantite) {
        return new EtablirAvenantCommande.Ligne(Optional.ofNullable(denree), Optional.ofNullable(quantite).map(BigDecimal::new));
    }

    private EtablirAvenantCommande avenant(CommandeFournisseur commande, List<EtablirAvenantCommande.Ligne> lignes) {
        return new EtablirAvenantCommande(locataire, commande.id(), new EtablirAvenantCommande.Demande(Optional.of("Ajustement"), lignes),
                new VersionAgregat(2), VALIDEUR);
    }

    @Test
    void doitConfirmerSurLaVersionLue() {
        // Arrange
        CommandeFournisseur commande = envoyee();

        // Act
        long version = new ConfirmerCommandeGestionnaire(acces(TOUT_LE_TENANT), horloge).traiter(new ConfirmerCommandeCommande(locataire,
                commande.id(), new VersionAgregat(2), VALIDEUR)).version();

        // Assert
        assertThat(version).isEqualTo(3);
        assertThat(commandes.charger(locataire, commande.id()).orElseThrow().etat()).isEqualTo(EtatCommandeFournisseur.CONFIRMEE);
    }

    @Test
    void doitRendreIntrouvableUneCommandeHorsPortee() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        ConfirmerCommandeGestionnaire horsPortee = new ConfirmerCommandeGestionnaire(acces(AUCUN_SITE), horloge);
        ConfirmerCommandeCommande confirmation = new ConfirmerCommandeCommande(locataire, commande.id(), new VersionAgregat(2), VALIDEUR);

        // Act & Assert
        assertThatExceptionOfType(CommandeIntrouvable.class).isThrownBy(() -> horsPortee.traiter(confirmation));
    }

    @Test
    void doitAnnoncerLAnnulationDUnBonEmisAvecLeCourrielDuCanal() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        canalAuCourriel(commande);

        // Act
        new AnnulerCommandeGestionnaire(acces(TOUT_LE_TENANT), receptions, services).traiter(new AnnulerCommandeCommande(locataire,
                commande.id(), Optional.of("Site fermé"), new VersionAgregat(2), VALIDEUR));

        // Assert
        assertThat(publies).containsExactly(new CommandeAnnulee(locataire, commande.id().valeur(), FAIT,
                Optional.of("commandes@nord.example")));
    }

    @Test
    void doitAnnulerUnBrouillonSansRienAnnoncer() {
        // Arrange
        CommandeFournisseur commande = brouillon();

        // Act
        long version = new AnnulerCommandeGestionnaire(acces(TOUT_LE_TENANT), receptions, services).traiter(new AnnulerCommandeCommande(
                locataire, commande.id(), Optional.of("Doublon"), VersionAgregat.INITIALE, VALIDEUR)).version();

        // Assert
        assertThat(version).isOne();
        assertThat(publies).isEmpty();
    }

    @Test
    void doitEtablirLAvenantEtLAnnoncer() {
        // Arrange
        CommandeFournisseur commande = envoyee();

        // Act
        AvenantEtabliVue etabli = avenants().traiter(avenant(commande, List.of(ligne(CommandeFabrique.POULET.valeur(), "3"))));

        // Assert
        assertThat(etabli).isEqualTo(new AvenantEtabliVue(1, 3));
        assertThat(publies).containsExactly(new AvenantEmis(locataire, commande.id().valeur(), FAIT, 1, Optional.empty()));
        assertThat(commandes.commande(locataire, commande.id()).orElseThrow().cycle().avenants()).hasSize(1);
    }

    @Test
    void doitRefuserUneLigneDAvenantSansDenree() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        EtablirAvenantCommande demande = avenant(commande, List.of(ligne(null, "3")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> avenants().traiter(demande))
                .satisfies(erreur -> assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("lignes",
                        CommandeFournisseur.AVENANT_LIGNE_INCONNUE)));
    }

    @Test
    void doitRefuserUneLigneDAvenantEnDouble() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        EtablirAvenantCommande demande = avenant(commande, List.of(ligne(CommandeFabrique.POULET.valeur(), "3"),
                ligne(CommandeFabrique.POULET.valeur(), "4")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> avenants().traiter(demande));
    }

    @Test
    void doitRefuserPlusDeCinqCentsLignesDAvenant() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        EtablirAvenantCommande demande = avenant(commande, Collections.nCopies(CommandeFournisseur.LIGNES_MAX + 1,
                ligne(CommandeFabrique.POULET.valeur(), "3")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> avenants().traiter(demande))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).containsExactly("lignes"));
    }

    @Test
    void doitRefuserUneLigneDAvenantSansQuantite() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        EtablirAvenantCommande demande = avenant(commande, List.of(ligne(CommandeFabrique.POULET.valeur(), null)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> avenants().traiter(demande))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).containsExactly("quantite"));
    }

    @Test
    void doitRefuserUnAvenantSansMotif() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        EtablirAvenantCommande demande = new EtablirAvenantCommande(locataire, commande.id(), new EtablirAvenantCommande.Demande(
                Optional.empty(), List.of(ligne(CommandeFabrique.POULET.valeur(), "3"))), new VersionAgregat(2), VALIDEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> avenants().traiter(demande))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).containsExactly("motif"));
    }

    @Test
    void doitRenvoyerLeCourrielEtLApiEnEchec() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        canalAuCourriel(commande);
        ConsignerSortEnvoiGestionnaire sorts = new ConsignerSortEnvoiGestionnaire(commandes, horloge);
        sorts.traiter(new ConsignerSortEnvoiCommande(locataire, commande.id(), CanalEnvoi.COURRIEL, 0, false));
        sorts.traiter(new ConsignerSortEnvoiCommande(locataire, commande.id(), CanalEnvoi.API, 0, false));

        // Act
        long version = new RenvoyerBonGestionnaire(acces(TOUT_LE_TENANT), services).traiter(new RenvoyerBonCommande(locataire,
                commande.id(), new VersionAgregat(4), VALIDEUR)).version();

        // Assert
        assertThat(version).isEqualTo(5);
        assertThat(publies).containsExactly(new BonDeCommandeRenvoye(locataire, commande.id().valeur(), 0,
                Optional.of("commandes@nord.example"), true));
    }

    @Test
    void doitRenvoyerParLApiSeulementSansAvisAuCourriel() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        canalAuCourriel(commande);
        new ConsignerSortEnvoiGestionnaire(commandes, horloge).traiter(new ConsignerSortEnvoiCommande(locataire, commande.id(),
                CanalEnvoi.API, 0, false));

        // Act
        new RenvoyerBonGestionnaire(acces(TOUT_LE_TENANT), services).traiter(new RenvoyerBonCommande(locataire, commande.id(),
                new VersionAgregat(3), VALIDEUR));

        // Assert
        assertThat(publies).containsExactly(new BonDeCommandeRenvoye(locataire, commande.id().valeur(), 0, Optional.empty(), true));
    }

    @Test
    void doitLeverLEchecALAccuse() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        ConsignerSortEnvoiGestionnaire sorts = new ConsignerSortEnvoiGestionnaire(commandes, horloge);
        sorts.traiter(new ConsignerSortEnvoiCommande(locataire, commande.id(), CanalEnvoi.API, 0, false));

        // Act
        boolean change = sorts.traiter(new ConsignerSortEnvoiCommande(locataire, commande.id(), CanalEnvoi.API, 0, true));

        // Assert
        assertThat(change).isTrue();
        assertThat(commandes.charger(locataire, commande.id()).orElseThrow().cycle().echecs().estVide()).isTrue();
    }

    @Test
    void doitIgnorerUnAccuseSansEchec() {
        // Arrange
        CommandeFournisseur commande = envoyee();

        // Act
        boolean change = new ConsignerSortEnvoiGestionnaire(commandes, horloge).traiter(new ConsignerSortEnvoiCommande(locataire,
                commande.id(), CanalEnvoi.API, 0, true));

        // Assert
        assertThat(change).isFalse();
        assertThat(commandes.charger(locataire, commande.id()).orElseThrow().revision().version()).isEqualTo(new VersionAgregat(2));
    }

    @Test
    void doitIgnorerLEchecDUnBonDepasseParUnAvenant() {
        // Arrange
        CommandeFournisseur commande = envoyee();

        // Act
        boolean change = new ConsignerSortEnvoiGestionnaire(commandes, horloge).traiter(new ConsignerSortEnvoiCommande(locataire,
                commande.id(), CanalEnvoi.API, 1, false));

        // Assert
        assertThat(change).isFalse();
        assertThat(commandes.charger(locataire, commande.id()).orElseThrow().cycle().echecs().estVide()).isTrue();
    }

    @Test
    void doitIgnorerLEchecDUneCommandeInconnue() {
        // Act
        boolean change = new ConsignerSortEnvoiGestionnaire(commandes, horloge).traiter(new ConsignerSortEnvoiCommande(locataire,
                new CommandeId(UUID.randomUUID()), CanalEnvoi.API, 0, false));

        // Assert
        assertThat(change).isFalse();
    }

    private static final class UniteImmediate implements UniteDeTravail {

        @Override
        public <T> T executer(Supplier<T> travail) {
            return travail.get();
        }
    }
}
