package ca.vinaitsolution.vinafoodservice.tarification.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.AccepterLignePrixCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.RejeterLignePrixCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.AccepterLignePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.RejeterLignePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.LignePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ChargementEnCours;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.LigneNonEnQuarantaine;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ListePrixIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Examen;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.MotifRejet;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.StatutLigne;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.ListePrixRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.PorteeTarificationFixe;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.SerialisationChargementsMemoire;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Examen d'une ligne en quarantaine sur doublures (VF-03, CA-7) : acceptation, rejet motivé, verrou, liste du tenant, portée. */
class ExamenLignePrixGestionnairesTest {

    private static final VersionAgregat V0 = VersionAgregat.INITIALE;
    private static final Instant EXAMINEE_LE = TarificationFabrique.INSTANT.plusSeconds(600);

    private final ListePrixRepositoryMemoire listes = new ListePrixRepositoryMemoire();
    private final PorteeTarification ecriture = PorteeTarificationFixe.ouverteA(PermissionTarification.ECRIRE);
    private final PorteeTarification sansEcriture = PorteeTarificationFixe.fermeeA(PermissionTarification.ECRIRE);
    private final HorlogeReglable horloge = new HorlogeReglable(EXAMINEE_LE);
    private final SerialisationChargementsMemoire serialisation = new SerialisationChargementsMemoire(Duration.ofMillis(1));
    private final AccepterLignePrixGestionnaire acceptation = new AccepterLignePrixGestionnaire(listes, ecriture, horloge, serialisation);
    private final RejeterLignePrixGestionnaire rejet = new RejeterLignePrixGestionnaire(listes, ecriture, horloge);
    private final ListePrix liste = enregistree();

    @Test
    void doitAccepterUneLigneEtRendreLaVersionSuivante() {
        // Act
        VersionEnregistreeVue vue = acceptation.traiter(accepter(2, V0));

        // Assert
        assertThat(vue).isEqualTo(new VersionEnregistreeVue(1));
    }

    @Test
    void doitRetenirLExaminateurEtLInstantDeLAcceptation() {
        // Act
        acceptation.traiter(accepter(2, V0));

        // Assert
        assertThat(ligne(2)).extracting(LignePrix::statut, LignePrix::examen).containsExactly(StatutLigne.ACCEPTEE,
                Optional.of(new Examen(TarificationFabrique.AUTEUR, EXAMINEE_LE, Optional.empty())));
    }

    @Test
    void doitAccepterSousLeVerrouDesChargementsDuFournisseur() {
        // Act
        acceptation.traiter(accepter(2, V0));

        // Assert
        assertThat(serialisation.demandes()).containsExactly(
                SerialisationChargementsMemoire.couple(liste.entete().locataire(), liste.entete().provenance().fournisseur()));
    }

    @Test
    void doitNeRienAccepterPendantUnChargementDuMemeFournisseur() {
        // Arrange
        serialisation.occuper(liste.entete().locataire(), liste.entete().provenance().fournisseur());
        AccepterLignePrixCommande commande = accepter(2, V0);

        // Act
        Throwable leve = catchThrowable(() -> acceptation.traiter(commande));

        // Assert
        assertThat(leve).isInstanceOf(ChargementEnCours.class);
        assertThat(ligne(2).statut()).isEqualTo(StatutLigne.EN_QUARANTAINE);
    }

    @Test
    void doitRejeterSansPrendreLeVerrouDesChargements() {
        // Act
        rejet.traiter(rejeter("Prix non négocié", V0));

        // Assert
        assertThat(serialisation.demandes()).isEmpty();
    }

    @Test
    void doitRejeterUneLigneAvecSonMotif() {
        // Act
        VersionEnregistreeVue vue = rejet.traiter(rejeter("  Prix non négocié ", V0));

        // Assert
        assertThat(vue).isEqualTo(new VersionEnregistreeVue(1));
        assertThat(ligne(2)).extracting(LignePrix::statut, LignePrix::examen).containsExactly(StatutLigne.REJETEE,
                Optional.of(new Examen(TarificationFabrique.AUTEUR, EXAMINEE_LE, Optional.of(new MotifRejet("Prix non négocié")))));
    }

    @Test
    void doitRefuserUnRejetSansMotifValable() {
        // Arrange
        RejeterLignePrixCommande commande = rejeter("ok", V0);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> rejet.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("motif", "tarification.ligne.motif-invalide"));
    }

    @Test
    void doitRefuserDExaminerUneLigneQuiNEstPasEnQuarantaine() {
        // Arrange
        AccepterLignePrixCommande commande = accepter(1, V0);

        // Act & Assert
        assertThatExceptionOfType(LigneNonEnQuarantaine.class).isThrownBy(() -> acceptation.traiter(commande));
    }

    @Test
    void doitRefuserUnExamenPrepareSurUneVersionDepassee() {
        // Arrange
        AccepterLignePrixCommande commande = accepter(2, new VersionAgregat(1));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> acceptation.traiter(commande));
    }

    @Test
    void doitRefuserUneListeDUnAutreTenant() {
        // Arrange
        AccepterLignePrixCommande commande = new AccepterLignePrixCommande(TarificationFabrique.locataire(), liste.entete().id(), 2, V0,
                TarificationFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ListePrixIntrouvable.class).isThrownBy(() -> acceptation.traiter(commande));
    }

    @Test
    void doitRefuserUneListeInconnue() {
        // Arrange
        RejeterLignePrixCommande commande = new RejeterLignePrixCommande(liste.entete().locataire(), new ListePrixId(UUID.randomUUID()),
                2, "Hors contrat", V0, TarificationFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ListePrixIntrouvable.class).isThrownBy(() -> rejet.traiter(commande));
    }

    @Test
    void doitExigerLaPermissionDEcrirePourAccepter() {
        // Arrange
        AccepterLignePrixGestionnaire horsPortee = new AccepterLignePrixGestionnaire(listes, sansEcriture, horloge, serialisation);
        AccepterLignePrixCommande commande = accepter(2, V0);

        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(() -> horsPortee.traiter(commande));
    }

    @Test
    void doitExigerLaPermissionDEcrirePourRejeter() {
        // Arrange
        RejeterLignePrixGestionnaire horsPortee = new RejeterLignePrixGestionnaire(listes, sansEcriture, horloge);
        RejeterLignePrixCommande commande = rejeter("Hors contrat", V0);

        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(() -> horsPortee.traiter(commande));
    }

    private ListePrix enregistree() {
        ListePrix enExamen = TarificationFabrique.liste(TarificationFabrique.locataire(), TarificationFabrique.appliquee(1, "DN-1", "4"),
                TarificationFabrique.enQuarantaine(2, "DN-2"));
        listes.ajouter(enExamen);
        return enExamen;
    }

    private AccepterLignePrixCommande accepter(int numero, VersionAgregat versionLue) {
        return new AccepterLignePrixCommande(liste.entete().locataire(), liste.entete().id(), numero, versionLue, TarificationFabrique.AUTEUR);
    }

    private RejeterLignePrixCommande rejeter(String motif, VersionAgregat versionLue) {
        return new RejeterLignePrixCommande(liste.entete().locataire(), liste.entete().id(), 2, motif, versionLue,
                TarificationFabrique.AUTEUR);
    }

    private LignePrix ligne(int numero) {
        return listes.charger(liste.entete().locataire(), liste.entete().id()).orElseThrow().ligne(numero).orElseThrow();
    }
}
