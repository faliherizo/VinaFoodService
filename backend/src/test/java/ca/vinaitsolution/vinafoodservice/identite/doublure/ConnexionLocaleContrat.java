package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.LienReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.LienReinitialisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresConnexionLocaleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteMotDePasse;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des ports de la connexion locale (ADR 0039), exécuté contre la doublure et contre PostgreSQL réel (LSP). */
public interface ConnexionLocaleContrat {

    Instant INSTANT = Instant.parse("2026-11-27T15:00:00Z");

    ParametresConnexionLocaleRepository parametres();

    CompteLocalRepository comptes();

    LienReinitialisationRepository liens();

    UtilisateurRepository utilisateurs();

    private CompteLocal compteOuvert() {
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(new LocataireId(UUID.randomUUID()), "local-" + UUID.randomUUID());
        utilisateurs().ajouter(utilisateur);
        CompteLocal compte = CompteLocal.ouvrir(utilisateur, new CourrielCompte("personne@exemple.qc.ca"));
        comptes().enregistrer(compte);
        return compte;
    }

    @Test
    default void doitRelireEtRemplacerLesParametresDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        parametres().enregistrer(ParametresConnexionLocale.parDefaut(locataire));
        ParametresConnexionLocale actifs = new ParametresConnexionLocale(locataire, true, 3, 30, 10, 12);

        // Act
        parametres().enregistrer(actifs);

        // Assert
        assertThat(parametres().charger(locataire)).contains(actifs);
        assertThat(parametres().charger(new LocataireId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    default void doitRelireLEtatDuCompteDansSonTenantSeulement() {
        // Arrange
        CompteLocal compte = compteOuvert();
        compte.definirMotDePasse(new EmpreinteMotDePasse("$argon2id$empreinte"));
        compte.enregistrerEchec(INSTANT, new ParametresConnexionLocale(compte.locataire(), true, 3, 15, 15, 8));
        compte.changerCourriel(new CourrielCompte("autre@exemple.qc.ca"));

        // Act
        comptes().enregistrer(compte);

        // Assert
        assertThat(comptes().charger(compte.locataire(), compte.utilisateur())).get().usingRecursiveComparison().isEqualTo(compte);
        assertThat(comptes().charger(new LocataireId(UUID.randomUUID()), compte.utilisateur())).isEmpty();
    }

    @Test
    default void doitRelirePourModificationLeCompteDuTenantSeulement() {
        // Arrange
        CompteLocal compte = compteOuvert();

        // Act
        Optional<CompteLocal> relu = comptes().chargerPourModification(compte.locataire(), compte.utilisateur());

        // Assert
        assertThat(relu).get().usingRecursiveComparison().isEqualTo(compte);
        assertThat(comptes().chargerPourModification(new LocataireId(UUID.randomUUID()), compte.utilisateur())).isEmpty();
    }

    @Test
    default void doitRelireUnVerrouillage() {
        // Arrange
        CompteLocal compte = compteOuvert();
        ParametresConnexionLocale parametres = new ParametresConnexionLocale(compte.locataire(), true, 3, 15, 15, 8);
        compte.enregistrerEchec(INSTANT, parametres);
        compte.enregistrerEchec(INSTANT, parametres);
        compte.enregistrerEchec(INSTANT, parametres);

        // Act
        comptes().enregistrer(compte);

        // Assert
        assertThat(comptes().charger(compte.locataire(), compte.utilisateur())).get()
                .satisfies(relu -> assertThat(relu.estEnAttente(INSTANT.plusMillis(500))).isTrue());
    }

    @Test
    default void doitRemplacerLeLienDuCompteEtLeConsommerUneSeuleFois() {
        // Arrange
        CompteLocal compte = compteOuvert();
        liens().remplacer(LienReinitialisation.emettre(compte, "a".repeat(64), INSTANT, Duration.ofMinutes(15)));
        LienReinitialisation nouveau = LienReinitialisation.emettre(compte, "b".repeat(64), INSTANT, Duration.ofMinutes(15));
        liens().remplacer(nouveau);

        // Act
        boolean premiere = liens().consommer(nouveau);

        // Assert
        assertThat(premiere).isTrue();
        assertThat(liens().consommer(nouveau)).isFalse();
        assertThat(liens().parEmpreinte(compte.locataire(), "a".repeat(64))).isEmpty();
        assertThat(liens().duCompte(compte.locataire(), compte.utilisateur())).isEmpty();
    }

    @Test
    default void doitRetrouverLeLienParSonEmpreinteDansSonTenantSeulement() {
        // Arrange
        CompteLocal compte = compteOuvert();
        LienReinitialisation lien = LienReinitialisation.emettre(compte, "c".repeat(64), INSTANT, Duration.ofMinutes(15));

        // Act
        liens().remplacer(lien);

        // Assert
        assertThat(liens().parEmpreinte(compte.locataire(), "c".repeat(64))).contains(lien);
        assertThat(liens().duCompte(compte.locataire(), compte.utilisateur())).contains(lien);
        assertThat(liens().parEmpreinte(new LocataireId(UUID.randomUUID()), "c".repeat(64))).isEqualTo(Optional.empty());
    }
}
