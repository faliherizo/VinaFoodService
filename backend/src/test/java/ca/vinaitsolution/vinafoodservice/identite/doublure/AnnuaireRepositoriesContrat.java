package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CorrespondanceGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.DefiSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.PlageReseauInterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.SecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CorrespondanceExistante;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.PlageExistante;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CorrespondanceGroupeRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.DefiSecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.PlageReseauRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.SecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CorrespondanceGroupeId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseauId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretChiffre;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Contrat des ports de données de l'annuaire et du second facteur (ADR 0045), exécuté contre les doublures et contre PostgreSQL réel
 * (LSP) : chaque lecture reste dans son tenant ; verrou optimiste ; unicités ; attributions « annuaire » remplacées.
 */
public interface AnnuaireRepositoriesContrat {

    Instant INSTANT = Instant.parse("2026-11-27T15:00:00Z");

    ParametresAnnuaireRepository parametres();

    CorrespondanceGroupeRepository correspondances();

    PlageReseauRepository plages();

    AttributionAnnuaireRepository attributions();

    CompteAnnuaireRepository comptes();

    SecondFacteurRepository facteurs();

    DefiSecondFacteurRepository defis();

    UtilisateurRepository utilisateurs();

    RoleRepository roles();

    private Utilisateur utilisateur(LocataireId locataire) {
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(locataire, "annuaire-" + UUID.randomUUID().toString().substring(0, 8));
        utilisateurs().ajouter(utilisateur);
        return utilisateur;
    }

    private Role role(LocataireId locataire) {
        Role role = IdentiteFabrique.role(locataire, "r" + UUID.randomUUID().toString().substring(0, 8), "inventaire.lire");
        roles().ajouter(role);
        return role;
    }

    @Test
    default void doitEnregistrerLAnnuaireSurLaVersionLueSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresAnnuaire actif = AnnuaireFabrique.actif(locataire);
        parametres().enregistrer(actif, VersionAgregat.INITIALE);
        ParametresAnnuaire perime = ParametresAnnuaire.initiaux(locataire);
        perime.configurer(actif.configuration().orElseThrow(), false,
                new Modification(VersionAgregat.INITIALE, new Acteur("autre"), INSTANT));

        // Act
        Throwable conflit = catchThrowable(() -> parametres().enregistrer(perime, VersionAgregat.INITIALE));

        // Assert
        assertThat(conflit).isInstanceOf(ModificationConcurrente.class);
        ParametresAnnuaire relus = parametres().charger(locataire);
        assertThat(relus.active()).isPresent();
        assertThat(relus.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(relus.revision().auteur()).contains(new Acteur("admin-acces"));
        assertThat(relus.configuration().orElseThrow().url().texte()).isEqualTo("ldaps://annuaire.exemple.local:636");
        assertThat(parametres().charger(new LocataireId(UUID.randomUUID())).active()).isEmpty();
    }

    @Test
    default void doitRefuserLaPremiereConfigurationSurUneVersionJamaisLueEtLaisserLAnnuaireNonConfigure() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresAnnuaire actif = AnnuaireFabrique.actif(locataire);

        // Act
        Throwable conflit = catchThrowable(() -> parametres().enregistrer(actif, new VersionAgregat(3)));

        // Assert
        assertThat(conflit).isInstanceOf(ModificationConcurrente.class);
        assertThat(parametres().charger(locataire).configuration()).isEmpty();
    }

    @Test
    default void doitAjouterLireEtRetirerLesCorrespondancesDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Role role = role(locataire);
        CorrespondanceGroupe correspondance = new CorrespondanceGroupe(new CorrespondanceGroupeId(UUID.randomUUID()), locataire,
                new NomDistinctif("cn=cuisiniers,dc=exemple"), role.id());
        correspondances().ajouter(correspondance);

        // Act
        Throwable doublon = catchThrowable(() -> correspondances().ajouter(new CorrespondanceGroupe(
                new CorrespondanceGroupeId(UUID.randomUUID()), locataire, new NomDistinctif("cn=cuisiniers,dc=exemple"), role.id())));

        // Assert
        assertThat(doublon).isInstanceOf(CorrespondanceExistante.class);
        assertThat(correspondances().correspondances(locataire)).containsExactly(correspondance);
        assertThat(correspondances().correspondances(new LocataireId(UUID.randomUUID()))).isEmpty();
        assertThat(correspondances().retirer(new LocataireId(UUID.randomUUID()), correspondance.id())).isFalse();
        assertThat(correspondances().retirer(locataire, correspondance.id())).isTrue();
        assertThat(correspondances().retirer(locataire, correspondance.id())).isFalse();
    }

    @Test
    default void doitAjouterLireEtRetirerLesPlagesDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PlageReseauInterne plage = new PlageReseauInterne(new PlageReseauId(UUID.randomUUID()), locataire, PlageReseau.lire("10.30.0.0/16"),
                "Pavillon");
        plages().ajouter(plage);

        // Act & Assert
        assertThatExceptionOfType(PlageExistante.class).isThrownBy(() -> plages().ajouter(new PlageReseauInterne(
                new PlageReseauId(UUID.randomUUID()), locataire, PlageReseau.lire("10.30.0.0/16"), "Doublon")));
    }

    @Test
    default void doitRelireEtRetirerLesPlagesDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PlageReseauInterne plage = new PlageReseauInterne(new PlageReseauId(UUID.randomUUID()), locataire, PlageReseau.lire("10.30.0.0/16"),
                "Pavillon");
        plages().ajouter(plage);

        // Act
        boolean ailleurs = plages().retirer(new LocataireId(UUID.randomUUID()), plage.id());

        // Assert
        assertThat(ailleurs).isFalse();
        assertThat(plages().plages(locataire)).containsExactly(plage);
        assertThat(plages().retirer(locataire, plage.id())).isTrue();
        assertThat(plages().plages(locataire)).isEmpty();
    }

    @Test
    default void doitRemplacerLesAttributionsDeLAnnuaireEtRendreLesRolesRetires() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Utilisateur utilisateur = utilisateur(locataire);
        Role cuisinier = role(locataire);
        Role plongeur = role(locataire);
        attributions().remplacer(locataire, utilisateur.id(), Set.of(cuisinier.id(), plongeur.id()));

        // Act
        Set<ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId> retires = attributions().remplacer(locataire, utilisateur.id(),
                Set.of(plongeur.id()));

        // Assert
        assertThat(retires).containsExactly(cuisinier.id());
        assertThat(attributions().remplacer(locataire, utilisateur.id(), Set.of())).containsExactly(plongeur.id());
    }

    @Test
    default void doitRelireEtVerrouillerLeCompteDAnnuaireDansSonTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Utilisateur utilisateur = utilisateur(locataire);
        CompteAnnuaire compte = CompteAnnuaire.ouvrir(utilisateur);
        compte.enregistrerEchec(INSTANT);
        compte.enregistrerSucces(INSTANT);
        compte.revoquerSessions();
        comptes().enregistrer(compte);

        // Act
        Optional<CompteAnnuaire> verrouille = comptes().chargerPourModification(locataire, utilisateur.id());

        // Assert
        assertThat(verrouille.orElseThrow().etat()).isEqualTo(compte.etat());
        assertThat(comptes().charger(locataire, utilisateur.id()).orElseThrow().etat()).isEqualTo(compte.etat());
        assertThat(comptes().charger(new LocataireId(UUID.randomUUID()), utilisateur.id())).isEmpty();
    }

    @Test
    default void doitRelireLeSecondFacteurEtSesCodesDeSecoursDansSonTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Utilisateur utilisateur = utilisateur(locataire);
        SecondFacteur facteur = SecondFacteur.enAttente(locataire, utilisateur.id(), new SecretChiffre("chiffre"));
        facteur.activer("000000", INSTANT, pas -> "000000");
        facteurs().enregistrer(facteur);
        facteurs().remplacerCodesSecours(locataire, utilisateur.id(), Set.of("a".repeat(64), "b".repeat(64)));

        // Act
        boolean consomme = facteurs().consommerCodeSecours(locataire, utilisateur.id(), "a".repeat(64));

        // Assert
        assertThat(consomme).isTrue();
        assertThat(facteurs().consommerCodeSecours(locataire, utilisateur.id(), "a".repeat(64))).isFalse();
        assertThat(facteurs().compterCodesSecours(locataire, utilisateur.id())).isEqualTo(1);
        assertThat(facteurs().chargerPourModification(locataire, utilisateur.id()).orElseThrow().etat()).isEqualTo(facteur.etat());
        assertThat(facteurs().charger(new LocataireId(UUID.randomUUID()), utilisateur.id())).isEmpty();
        assertThat(facteurs().supprimer(locataire, utilisateur.id())).isTrue();
        assertThat(facteurs().charger(locataire, utilisateur.id())).isEmpty();
        assertThat(facteurs().compterCodesSecours(locataire, utilisateur.id())).isZero();
        assertThat(facteurs().supprimer(locataire, utilisateur.id())).isFalse();
    }

    @Test
    default void doitRelireCompterEtConsommerLeDefiDansSonTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Utilisateur utilisateur = utilisateur(locataire);
        String empreinte = UUID.randomUUID().toString().replace("-", "").repeat(2);
        DefiSecondFacteur defi = DefiSecondFacteur.emettre(locataire, empreinte,
                new DefiSecondFacteur.Porteur(utilisateur.id(), MethodeAuthentification.ANNUAIRE, 4), INSTANT.truncatedTo(ChronoUnit.SECONDS));
        defis().enregistrer(defi);
        defis().enregistrer(defi.apresUnEssai());

        // Act
        Optional<DefiSecondFacteur> relu = defis().chargerPourModification(locataire, empreinte);

        // Assert
        assertThat(relu).contains(defi.apresUnEssai());
        assertThat(defis().chargerPourModification(new LocataireId(UUID.randomUUID()), empreinte)).isEmpty();
        defis().supprimer(locataire, empreinte);
        assertThat(defis().chargerPourModification(locataire, empreinte)).isEmpty();
    }

    @Test
    default void doitRetirerLesDefisExpiresOuEpuisesDuSeulTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Utilisateur utilisateur = utilisateur(locataire);
        LocataireId autre = new LocataireId(UUID.randomUUID());
        Instant emis = INSTANT.truncatedTo(ChronoUnit.SECONDS);
        DefiSecondFacteur.Porteur porteur = new DefiSecondFacteur.Porteur(utilisateur.id(), MethodeAuthentification.LOCALE, 0);
        DefiSecondFacteur expire = DefiSecondFacteur.emettre(locataire, empreinte("a"), porteur,
                emis.minus(DefiSecondFacteur.VALIDITE).minusSeconds(1));
        DefiSecondFacteur epuise = new DefiSecondFacteur(locataire, empreinte("b"), porteur, emis.plus(DefiSecondFacteur.VALIDITE),
                DefiSecondFacteur.ESSAIS_MAXIMUM);
        DefiSecondFacteur valable = DefiSecondFacteur.emettre(locataire, empreinte("c"), porteur, emis);
        DefiSecondFacteur ailleurs = DefiSecondFacteur.emettre(autre, empreinte("d"),
                new DefiSecondFacteur.Porteur(utilisateur(autre).id(), MethodeAuthentification.LOCALE, 0), emis.minus(Duration.ofHours(1)));
        List.of(expire, epuise, valable, ailleurs).forEach(defis()::enregistrer);

        // Act
        int retires = defis().supprimerEchus(locataire, emis, 10);

        // Assert
        assertThat(retires).isEqualTo(2);
        assertThat(defis().chargerPourModification(locataire, valable.empreinte())).isPresent();
        assertThat(defis().chargerPourModification(locataire, expire.empreinte())).isEmpty();
        assertThat(defis().chargerPourModification(locataire, epuise.empreinte())).isEmpty();
        assertThat(defis().chargerPourModification(autre, ailleurs.empreinte())).isPresent();
    }

    private static String empreinte(String lettre) {
        return lettre.repeat(64);
    }
}
