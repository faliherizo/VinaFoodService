package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne.Description;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.JetonScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ProtectionAdministration;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.NomGroupeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.NomUtilisateurDejaUtilise;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionFederationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.JetonScimRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ProtectionAdministrationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomUtilisateurScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PreuveSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des ports du provisionnement SCIM (ADR 0111), exécuté contre les doublures et contre PostgreSQL (LSP). */
public interface ProvisionnementRepositoriesContrat {

    JetonScimRepository jetons();

    CompteProvisionneRepository comptes();

    GroupeProvisionneRepository groupes();

    AttributionFederationRepository federation();

    ProtectionAdministrationRepository protections();

    UtilisateurRepository utilisateurs();

    RoleRepository roles();

    private CompteProvisionne compte(LocataireId locataire, String nom) {
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(locataire, nom);
        utilisateurs().ajouter(utilisateur);
        CompteProvisionne compte = new CompteProvisionne(utilisateur.id(), locataire, new NomUtilisateurScim(nom),
                new IdentifiantExterneScim("oid-" + nom));
        comptes().ajouter(compte);
        return compte;
    }

    private RoleId role(LocataireId locataire, String code) {
        Role role = IdentiteFabrique.role(locataire, code, "menu.lire");
        roles().ajouter(role);
        return role.id();
    }

    private static GroupeProvisionne groupe(LocataireId locataire, String nom, Set<UtilisateurId> membres) {
        return GroupeProvisionne.creer(new GroupeProvisionneId(UUID.randomUUID()), locataire,
                new Description(new NomGroupe(nom), Optional.empty()), membres);
    }

    @Test
    default void doitRemplacerPuisRetirerLeJetonDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Instant emis = Instant.now().truncatedTo(ChronoUnit.MICROS);
        jetons().remplacer(JetonScim.emettre(locataire, new SecretScim("a".repeat(43)), emis));
        JetonScim nouveau = JetonScim.emettre(locataire, new SecretScim("b".repeat(43)), emis.plusSeconds(60));

        // Act
        jetons().remplacer(nouveau);

        // Assert
        assertThat(jetons().charger(locataire)).contains(nouveau);
        assertThat(jetons().charger(new LocataireId(UUID.randomUUID()))).isEmpty();
        jetons().retirer(locataire);
        assertThat(jetons().charger(locataire)).isEmpty();
    }

    @Test
    default void doitRelireRenommerEtRetirerUnCompteProvisionne() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CompteProvisionne compte = compte(locataire, "jtremblay");
        CompteProvisionne renomme = compte.renomme(new NomUtilisateurScim("jeanne.tremblay"));

        // Act
        comptes().mettreAJour(renomme);

        // Assert
        assertThat(comptes().charger(locataire, compte.utilisateur())).contains(renomme);
        assertThat(comptes().charger(new LocataireId(UUID.randomUUID()), compte.utilisateur())).isEmpty();
        comptes().retirer(renomme);
        assertThat(comptes().charger(locataire, compte.utilisateur())).isEmpty();
    }

    @Test
    default void doitRefuserUnNomDUtilisateurDejaPrisSansEgardALaCasse() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        compte(locataire, "jtremblay");
        Utilisateur autre = IdentiteFabrique.utilisateur(locataire, "autre");
        utilisateurs().ajouter(autre);
        CompteProvisionne memeNom = new CompteProvisionne(autre.id(), locataire, new NomUtilisateurScim("JTremblay"),
                new IdentifiantExterneScim("oid-autre"));

        // Act & Assert
        assertThatExceptionOfType(NomUtilisateurDejaUtilise.class).isThrownBy(() -> comptes().ajouter(memeNom));
    }

    @Test
    default void doitRefuserUnIdentifiantExterneDejaPris() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CompteProvisionne jeanne = compte(locataire, "jtremblay");
        Utilisateur autre = IdentiteFabrique.utilisateur(locataire, "autre");
        utilisateurs().ajouter(autre);
        CompteProvisionne memeExterne = new CompteProvisionne(autre.id(), locataire, new NomUtilisateurScim("autre"),
                jeanne.identifiantExterne());

        // Act & Assert
        assertThatExceptionOfType(NomUtilisateurDejaUtilise.class).isThrownBy(() -> comptes().ajouter(memeExterne));
    }

    @Test
    default void doitRefuserDeRenommerUnCompteAuNomDUnAutre() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        compte(locataire, "jtremblay");
        CompteProvisionne paul = compte(locataire, "pgagnon");

        // Act & Assert
        assertThatExceptionOfType(NomUtilisateurDejaUtilise.class)
                .isThrownBy(() -> comptes().mettreAJour(paul.renomme(new NomUtilisateurScim("JTREMBLAY"))));
    }

    @Test
    default void doitNeReconnaitreQueLesComptesProvisionnesDuTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CompteProvisionne jeanne = compte(locataire, "jtremblay");
        UtilisateurId inconnu = new UtilisateurId(UUID.randomUUID());

        // Act
        Set<UtilisateurId> provisionnes = comptes().provisionnesParmi(locataire, Set.of(jeanne.utilisateur(), inconnu));

        // Assert
        assertThat(provisionnes).containsExactly(jeanne.utilisateur());
        assertThat(comptes().provisionnesParmi(locataire, Set.of())).isEmpty();
        assertThat(comptes().provisionnesParmi(new LocataireId(UUID.randomUUID()), Set.of(jeanne.utilisateur()))).isEmpty();
    }

    @Test
    default void doitRelireUnGroupeSaDescriptionSesMembresEtSesRoles() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CompteProvisionne jeanne = compte(locataire, "jtremblay");
        CompteProvisionne paul = compte(locataire, "pgagnon");
        GroupeProvisionne groupe = groupe(locataire, "Cuisiniers", Set.of(jeanne.utilisateur()));
        groupes().ajouter(groupe);
        RoleId cuisinier = role(locataire, "cuisinier");
        groupe.lierRoles(Set.of(cuisinier));
        groupe.remplacerMembres(Set.of(paul.utilisateur()));
        groupe.decrire(new Description(new NomGroupe("Chefs"), Optional.of(new IdentifiantExterneScim("g-1"))));

        // Act
        groupes().mettreAJour(groupe);

        // Assert
        GroupeProvisionne relu = groupes().charger(locataire, groupe.id()).orElseThrow();
        assertThat(relu.description()).isEqualTo(groupe.description());
        assertThat(relu.membres()).containsExactly(paul.utilisateur());
        assertThat(relu.roles()).containsExactly(cuisinier);
        assertThat(groupes().charger(new LocataireId(UUID.randomUUID()), groupe.id())).isEmpty();
    }

    @Test
    default void doitRefuserUnNomDeGroupeDejaPrisSansEgardALaCasse() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        groupes().ajouter(groupe(locataire, "Cuisiniers", Set.of()));
        GroupeProvisionne doublon = groupe(locataire, "cuisiniers", Set.of());

        // Act & Assert
        assertThatExceptionOfType(NomGroupeDejaUtilise.class).isThrownBy(() -> groupes().ajouter(doublon));
    }

    @Test
    default void doitRefuserDeRenommerUnGroupeAuNomDUnAutre() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        groupes().ajouter(groupe(locataire, "Cuisiniers", Set.of()));
        GroupeProvisionne autre = groupe(locataire, "Chefs", Set.of());
        groupes().ajouter(autre);
        autre.decrire(new Description(new NomGroupe("CUISINIERS"), Optional.empty()));

        // Act & Assert
        assertThatExceptionOfType(NomGroupeDejaUtilise.class).isThrownBy(() -> groupes().mettreAJour(autre));
    }

    @Test
    default void doitReunirLesRolesDesGroupesDuMembreEtLeRetirerDeTousSesGroupes() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CompteProvisionne jeanne = compte(locataire, "jtremblay");
        RoleId cuisinier = role(locataire, "cuisinier");
        RoleId commis = role(locataire, "commis");
        GroupeProvisionne cuisiniers = groupe(locataire, "Cuisiniers", Set.of(jeanne.utilisateur()));
        cuisiniers.lierRoles(Set.of(cuisinier));
        GroupeProvisionne commisGroupe = groupe(locataire, "Commis", Set.of(jeanne.utilisateur()));
        commisGroupe.lierRoles(Set.of(commis, cuisinier));
        groupes().ajouter(cuisiniers);
        groupes().ajouter(commisGroupe);

        // Act
        Set<RoleId> roles = groupes().rolesDuMembre(locataire, jeanne.utilisateur());

        // Assert
        assertThat(roles).containsExactlyInAnyOrder(cuisinier, commis);
        groupes().retirerDesGroupes(locataire, jeanne.utilisateur());
        assertThat(groupes().rolesDuMembre(locataire, jeanne.utilisateur())).isEmpty();
        assertThat(groupes().charger(locataire, cuisiniers.id()).orElseThrow().roles()).containsExactly(cuisinier);
    }

    @Test
    default void doitRetirerUnGroupe() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CompteProvisionne jeanne = compte(locataire, "jtremblay");
        GroupeProvisionne groupe = groupe(locataire, "Cuisiniers", Set.of(jeanne.utilisateur()));
        groupe.lierRoles(Set.of(role(locataire, "cuisinier")));
        groupes().ajouter(groupe);

        // Act
        groupes().retirer(groupe);

        // Assert
        assertThat(groupes().charger(locataire, groupe.id())).isEmpty();
        assertThat(groupes().rolesDuMembre(locataire, jeanne.utilisateur())).isEmpty();
    }

    @Test
    default void doitRemplacerLesRolesDeFederationEtRendreCeuxRetires() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CompteProvisionne jeanne = compte(locataire, "jtremblay");
        RoleId cuisinier = role(locataire, "cuisinier");
        RoleId commis = role(locataire, "commis");
        federation().remplacer(locataire, jeanne.utilisateur(), Set.of(cuisinier, commis));

        // Act
        Set<RoleId> retires = federation().remplacer(locataire, jeanne.utilisateur(), Set.of(commis));

        // Assert
        assertThat(retires).containsExactly(cuisinier);
        assertThat(federation().remplacer(locataire, jeanne.utilisateur(), Set.of(commis))).isEmpty();
        assertThat(federation().remplacer(locataire, jeanne.utilisateur(), Set.of())).containsExactly(commis);
    }

    @Test
    default void doitRelireEtRemplacerLaProtectionDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        protections().enregistrer(ProtectionAdministration.parDefaut(locataire));
        ProtectionAdministration exigee = new ProtectionAdministration(locataire, true, new PreuveSecondFacteur("c1"));

        // Act
        protections().enregistrer(exigee);

        // Assert
        assertThat(protections().charger(locataire)).contains(exigee);
        assertThat(protections().charger(new LocataireId(UUID.randomUUID()))).isEmpty();
    }
}
