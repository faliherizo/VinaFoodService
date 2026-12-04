package ca.vinaitsolution.vinafoodservice.tarification.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.LignePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.LignePrixIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.EtatListe;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Examen;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.MotifRejet;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.StatutLigne;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Liste de prix (VF-03, CA-4, CA-5 et CA-7) : rejet entier, état et compteurs déduits des lignes, examen sur la version lue. */
class ListePrixTest {

    private static final LignePrix APPLIQUEE = TarificationFabrique.appliquee(1, "DN-1", "4.5");
    private static final LignePrix QUARANTAINE = TarificationFabrique.enQuarantaine(2, "DN-2");
    private static final LignePrix ERRONEE = TarificationFabrique.erronee(3);

    @Test
    void doitRejeterEntiereUneListeDontUneLigneEstEnErreurEtNeGarderQueSesErreurs() {
        // Act
        ListePrix liste = TarificationFabrique.liste(TarificationFabrique.locataire(), APPLIQUEE, ERRONEE, QUARANTAINE,
                TarificationFabrique.erronee(4));

        // Assert
        assertThat(liste).extracting(ListePrix::etat, ListePrix::nombreLignes, ListePrix::enErreur, ListePrix::enQuarantaine,
                l -> l.lignes().stream().map(LignePrix::numero).toList())
                .containsExactly(EtatListe.REJETEE, 4, 2, 0, List.of(3, 4));
    }

    @Test
    void doitMettreEnExamenUneListeDontUneLigneEstEnQuarantaine() {
        // Act
        ListePrix liste = TarificationFabrique.liste(TarificationFabrique.locataire(), APPLIQUEE, QUARANTAINE);

        // Assert
        assertThat(liste).extracting(ListePrix::etat, ListePrix::nombreLignes, ListePrix::enErreur, ListePrix::enQuarantaine,
                ListePrix::lignes).containsExactly(EtatListe.EN_EXAMEN, 2, 0, 1, List.of(APPLIQUEE, QUARANTAINE));
    }

    @Test
    void doitAppliquerUneListeSansQuarantaineNiErreur() {
        // Act
        ListePrix liste = TarificationFabrique.liste(TarificationFabrique.locataire(), APPLIQUEE);

        // Assert
        assertThat(liste).extracting(ListePrix::etat, ListePrix::enErreur, ListePrix::enQuarantaine)
                .containsExactly(EtatListe.APPLIQUEE, 0, 0);
    }

    @Test
    void doitNaitreALaVersionInitialeDeSonChargement() {
        // Act
        ListePrix liste = TarificationFabrique.liste(TarificationFabrique.locataire(), APPLIQUEE);

        // Assert
        assertThat(liste.revision()).isEqualTo(Revision.initiale(TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT));
    }

    @Test
    void doitAccepterUneLigneEtDevenirAppliqueeALaVersionSuivante() {
        // Arrange
        ListePrix liste = TarificationFabrique.liste(TarificationFabrique.locataire(), APPLIQUEE, QUARANTAINE);

        // Act
        ListePrix examinee = liste.examiner(2, Optional.empty(), TarificationFabrique.surVersion(liste));

        // Assert
        assertThat(examinee).extracting(ListePrix::etat, ListePrix::enQuarantaine, l -> l.revision().version(), ListePrix::entete,
                l -> l.ligne(1), l -> l.ligne(2).map(LignePrix::statut), l -> l.ligne(2).flatMap(LignePrix::examen))
                .containsExactly(EtatListe.APPLIQUEE, 0, new VersionAgregat(1), liste.entete(), Optional.of(APPLIQUEE),
                        Optional.of(StatutLigne.ACCEPTEE), Optional.of(new Examen(TarificationFabrique.AUTEUR,
                                TarificationFabrique.INSTANT.plusSeconds(60), Optional.empty())));
    }

    @Test
    void doitRejeterUneLigneAvecSonMotif() {
        // Arrange
        ListePrix liste = TarificationFabrique.liste(TarificationFabrique.locataire(), APPLIQUEE, QUARANTAINE);
        MotifRejet motif = new MotifRejet("Hors contrat");

        // Act
        ListePrix examinee = liste.examiner(2, Optional.of(motif), TarificationFabrique.surVersion(liste));

        // Assert
        assertThat(examinee).extracting(ListePrix::etat, ListePrix::nombreLignes, l -> l.ligne(2).map(LignePrix::statut),
                l -> l.ligne(2).flatMap(LignePrix::examen).flatMap(Examen::motif))
                .containsExactly(EtatListe.APPLIQUEE, 2, Optional.of(StatutLigne.REJETEE), Optional.of(motif));
    }

    @Test
    void doitRefuserDExaminerUneLigneInconnue() {
        // Arrange
        ListePrix liste = TarificationFabrique.liste(TarificationFabrique.locataire(), APPLIQUEE, QUARANTAINE);

        // Act & Assert
        assertThatExceptionOfType(LignePrixIntrouvable.class)
                .isThrownBy(() -> liste.examiner(9, Optional.empty(), TarificationFabrique.surVersion(liste)));
    }

    @Test
    void doitRefuserUnExamenPrepareSurUneVersionDepassee() {
        // Arrange
        ListePrix liste = TarificationFabrique.liste(TarificationFabrique.locataire(), APPLIQUEE, QUARANTAINE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> liste.examiner(2, Optional.empty(), TarificationFabrique.surVersion(1)));
    }

    @Test
    void doitNeTrouverAucuneLigneSousUnNumeroAbsent() {
        // Arrange
        ListePrix liste = TarificationFabrique.liste(TarificationFabrique.locataire(), APPLIQUEE);

        // Act
        Optional<LignePrix> ligne = liste.ligne(2);

        // Assert
        assertThat(ligne).isEmpty();
    }
}
