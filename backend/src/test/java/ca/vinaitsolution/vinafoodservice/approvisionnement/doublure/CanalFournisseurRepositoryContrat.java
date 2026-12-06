package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CanalFournisseurLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CanalVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CanalFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CanalFournisseurRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat des ports du canal d'envoi, exécuté contre la doublure et contre PostgreSQL (LSP) : absent avant le premier réglage, écrit
 * sur la version lue, relu dans son tenant seulement, refus concurrent nommant l'auteur courant.
 */
public interface CanalFournisseurRepositoryContrat {

    Acteur AUTEUR = new Acteur("conseillere-essai");
    Instant INSTANT = Instant.parse("2026-12-05T15:00:00Z");

    CanalFournisseurRepository canaux();

    CanalFournisseurLecture lecture();

    @Test
    default void doitNeRienRelireAvantLePremierReglage() {
        // Act
        Optional<CanalVue> canal = lecture().canal(new LocataireId(UUID.randomUUID()), new FournisseurId(UUID.randomUUID()));

        // Assert
        assertThat(canal).isEmpty();
    }

    @Test
    default void doitRelireLePremierReglage() {
        // Arrange
        CanalFournisseur canal = regler(new LocataireId(UUID.randomUUID()), new FournisseurId(UUID.randomUUID()), 0,
                Optional.of("commandes@nord.example"));

        // Act
        canaux().enregistrer(canal, VersionAgregat.INITIALE);

        // Assert
        assertThat(lecture().canal(canal.locataire(), canal.fournisseur())).contains(new CanalVue(Optional.of("commandes@nord.example"), 1));
        assertThat(lecture().canal(new LocataireId(UUID.randomUUID()), canal.fournisseur())).isEmpty();
    }

    @Test
    default void doitRetirerLeCourrielSurLaVersionLue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        FournisseurId fournisseur = new FournisseurId(UUID.randomUUID());
        canaux().enregistrer(regler(locataire, fournisseur, 0, Optional.of("commandes@nord.example")), VersionAgregat.INITIALE);

        // Act
        canaux().enregistrer(regler(locataire, fournisseur, 1, Optional.empty()), new VersionAgregat(1));

        // Assert
        assertThat(lecture().canal(locataire, fournisseur)).contains(new CanalVue(Optional.empty(), 2));
    }

    @Test
    default void doitRefuserUnSecondPremierReglage() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        FournisseurId fournisseur = new FournisseurId(UUID.randomUUID());
        canaux().enregistrer(regler(locataire, fournisseur, 0, Optional.empty()), VersionAgregat.INITIALE);
        CanalFournisseur concurrent = regler(locataire, fournisseur, 0, Optional.of("autre@nord.example"));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> canaux().enregistrer(concurrent, VersionAgregat.INITIALE))
                .satisfies(refus -> assertThat(refus.sujetAuteur()).contains(AUTEUR.sujet()));
    }

    @Test
    default void doitRefuserUneMiseAJourSurUneVersionPerimee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        FournisseurId fournisseur = new FournisseurId(UUID.randomUUID());
        canaux().enregistrer(regler(locataire, fournisseur, 0, Optional.empty()), VersionAgregat.INITIALE);
        canaux().enregistrer(regler(locataire, fournisseur, 1, Optional.empty()), new VersionAgregat(1));
        CanalFournisseur perime = regler(locataire, fournisseur, 1, Optional.of("autre@nord.example"));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> canaux().enregistrer(perime, new VersionAgregat(1)));
    }

    @Test
    default void doitRefuserUneMiseAJourDUnCanalJamaisRegle() {
        // Arrange
        CanalFournisseur inconnu = regler(new LocataireId(UUID.randomUUID()), new FournisseurId(UUID.randomUUID()), 3, Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> canaux().enregistrer(inconnu, new VersionAgregat(3)));
    }

    private static CanalFournisseur regler(LocataireId locataire, FournisseurId fournisseur, long versionLue, Optional<String> courriel) {
        return CanalFournisseur.regler(locataire, fournisseur, courriel.map(AdresseCourriel::new),
                new Modification(new VersionAgregat(versionLue), AUTEUR, INSTANT));
    }
}
