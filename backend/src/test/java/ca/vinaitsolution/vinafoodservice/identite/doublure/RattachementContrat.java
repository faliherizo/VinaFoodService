package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.IdentiteExterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.InvitationRattachement;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.IdentiteDejaRattachee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.IdentiteExterneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.InvitationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteExterneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.ReferenceExterne;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des ports de rattachement, exécuté contre la doublure et contre PostgreSQL (ADR 0009, ADR 0036). */
public interface RattachementContrat {

    Instant EXPIRATION = Instant.parse("2026-11-28T12:00:00Z");

    IdentiteExterneRepository identites();

    InvitationRepository invitations();

    /** Compte inscrit au tenant. */
    Utilisateur compte();

    private static IdentiteExterne identite(Utilisateur compte, String sujet) {
        return new IdentiteExterne(new IdentiteExterneId(UUID.randomUUID()), compte.locataire(), compte.id(),
                new ReferenceExterne("https://idp.exemple.ca/a", sujet));
    }

    private static InvitationRattachement invitation(Utilisateur compte) {
        return new InvitationRattachement(compte.locataire(), compte.id(), (UUID.randomUUID() + "" + UUID.randomUUID())
                .replace("-", ""), EXPIRATION);
    }

    @Test
    default void doitRelireUneIdentiteDansSonTenantSeulement() {
        // Arrange
        IdentiteExterne identite = identite(compte(), "abc");

        // Act
        identites().ajouter(identite);

        // Assert
        assertThat(identites().charger(identite.locataire(), identite.id())).contains(identite);
        assertThat(identites().parReference(identite.locataire(), identite.reference())).contains(identite);
        assertThat(identites().parReference(new LocataireId(UUID.randomUUID()), identite.reference())).isEmpty();
    }

    @Test
    default void doitAdmettrePlusieursIdentitesParCompte() {
        // Arrange
        Utilisateur compte = compte();
        identites().ajouter(identite(compte, "abc"));
        IdentiteExterne seconde = identite(compte, "def");

        // Act
        identites().ajouter(seconde);

        // Assert
        assertThat(identites().charger(compte.locataire(), seconde.id())).contains(seconde);
    }

    @Test
    default void doitRefuserUneIdentiteDejaRattachee() {
        // Arrange
        Utilisateur compte = compte();
        identites().ajouter(identite(compte, "abc"));
        IdentiteExterne doublon = identite(compte, "abc");

        // Act & Assert
        assertThatExceptionOfType(IdentiteDejaRattachee.class).isThrownBy(() -> identites().ajouter(doublon));
    }

    @Test
    default void doitRetirerUneIdentite() {
        // Arrange
        IdentiteExterne identite = identite(compte(), "abc");
        identites().ajouter(identite);

        // Act
        identites().retirer(identite);

        // Assert
        assertThat(identites().charger(identite.locataire(), identite.id())).isEmpty();
    }

    @Test
    default void doitConsommerUneInvitationUneSeuleFois() {
        // Arrange
        InvitationRattachement invitation = invitation(compte());
        invitations().ajouter(invitation);

        // Act
        boolean premiere = invitations().consommer(invitation);

        // Assert
        assertThat(premiere).isTrue();
        assertThat(invitations().consommer(invitation)).isFalse();
        assertThat(invitations().parEmpreinte(invitation.locataire(), invitation.empreinte())).isEmpty();
    }

    @Test
    default void doitRemplacerLInvitationPrecedenteDuCompte() {
        // Arrange
        Utilisateur compte = compte();
        InvitationRattachement premiere = invitation(compte);
        invitations().ajouter(premiere);
        InvitationRattachement seconde = invitation(compte);

        // Act
        invitations().ajouter(seconde);

        // Assert
        assertThat(invitations().parEmpreinte(compte.locataire(), premiere.empreinte())).isEmpty();
        assertThat(invitations().parEmpreinte(compte.locataire(), seconde.empreinte())).contains(seconde);
    }
}
