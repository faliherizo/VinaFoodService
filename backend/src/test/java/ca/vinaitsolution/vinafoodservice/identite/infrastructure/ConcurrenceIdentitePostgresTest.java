package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.DefiSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.LienReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.SecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionFederationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.DefiSecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.LienReinitialisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.SecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretChiffre;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Garanties de sécurité de l'identité sous concurrence (VF-67) : la seconde transaction attend la première, puis constate son effet.
 * Usage unique des liens et des codes de secours, un seul lien par compte, un rôle attribué une seule fois, purge bornée des défis.
 */
class ConcurrenceIdentitePostgresTest extends IntegrationPostgres {

    private static final int DELAI_SECONDES = 60;
    private static final Instant INSTANT = Instant.parse("2026-11-27T15:00:00Z");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private UtilisateurRepository utilisateurs;
    @Autowired
    private RoleRepository roles;
    @Autowired
    private CompteLocalRepository comptes;
    @Autowired
    private LienReinitialisationRepository liens;
    @Autowired
    private SecondFacteurRepository facteurs;
    @Autowired
    private DefiSecondFacteurRepository defis;
    @Autowired
    private AttributionAnnuaireRepository annuaire;
    @Autowired
    private AttributionFederationRepository federation;
    @Autowired
    private TransactionTemplate transaction;

    private Utilisateur utilisateur;

    @BeforeEach
    void inscrireLaPersonne() {
        utilisateur = IdentiteFabrique.utilisateur(locataire, "concurrent-" + UUID.randomUUID());
        utilisateurs.ajouter(utilisateur);
    }

    @Test
    void doitConsommerUnLienUneSeuleFoisMalgreDeuxDemandesSimultanees() {
        // Arrange
        LienReinitialisation lien = lien(compte());
        liens.remplacer(lien);

        // Act
        Issues<Boolean> issues = simultanement(() -> liens.consommer(lien));

        // Assert
        assertThat(issues).isEqualTo(new Issues<>(true, false));
    }

    @Test
    void doitGarderUnSeulLienParCompteMalgreDeuxEmissionsSimultanees() {
        // Arrange
        CompteLocal compte = compte();
        LienReinitialisation premier = lien(compte);
        LienReinitialisation second = lien(compte);
        List<LienReinitialisation> aEmettre = new CopyOnWriteArrayList<>(List.of(premier, second));

        // Act
        simultanement(() -> {
            liens.remplacer(aEmettre.removeFirst());
            return true;
        });

        // Assert
        assertThat(liens.duCompte(locataire, utilisateur.id())).contains(second);
        assertThat(liens.parEmpreinte(locataire, premier.empreinte())).isEmpty();
    }

    @Test
    void doitConsommerUnCodeDeSecoursUneSeuleFoisMalgreDeuxDemandesSimultanees() {
        // Arrange
        String code = empreinte();
        facteurs.enregistrer(SecondFacteur.enAttente(locataire, utilisateur.id(), new SecretChiffre("chiffre")));
        facteurs.remplacerCodesSecours(locataire, utilisateur.id(), Set.of(code, empreinte()));

        // Act
        Issues<Boolean> issues = simultanement(() -> facteurs.consommerCodeSecours(locataire, utilisateur.id(), code));

        // Assert
        assertThat(issues).isEqualTo(new Issues<>(true, false));
        assertThat(facteurs.compterCodesSecours(locataire, utilisateur.id())).isOne();
    }

    @Test
    void doitRefuserLeCodeDeSecoursDUnAutreTenantSansLeConsommer() {
        // Arrange
        String code = empreinte();
        facteurs.enregistrer(SecondFacteur.enAttente(locataire, utilisateur.id(), new SecretChiffre("chiffre")));
        facteurs.remplacerCodesSecours(locataire, utilisateur.id(), Set.of(code));

        // Act
        boolean consomme = facteurs.consommerCodeSecours(new LocataireId(UUID.randomUUID()), utilisateur.id(), code);

        // Assert
        assertThat(consomme).isFalse();
        assertThat(facteurs.compterCodesSecours(locataire, utilisateur.id())).isOne();
    }

    @Test
    void doitRefuserLeLienDUnAutreTenantSansLeConsommer() {
        // Arrange
        LienReinitialisation lien = lien(compte());
        liens.remplacer(lien);
        LienReinitialisation detourne = new LienReinitialisation(new LocataireId(UUID.randomUUID()), lien.utilisateur(), lien.empreinte(),
                lien.emisLe(), lien.expireLe());

        // Act
        boolean consomme = liens.consommer(detourne);

        // Assert
        assertThat(consomme).isFalse();
        assertThat(liens.duCompte(locataire, utilisateur.id())).contains(lien);
    }

    @Test
    void doitAttribuerLeRoleUneSeuleFoisMalgreDeuxConnexionsSimultanees() {
        // Arrange
        Role role = IdentiteFabrique.role(locataire, "cuisinier", "menu.lire");
        roles.ajouter(role);

        // Act
        simultanement(() -> annuaire.remplacer(locataire, utilisateur.id(), Set.of(role.id())));

        // Assert
        assertThat(sources()).containsExactly("annuaire");
    }

    @Test
    void doitGarderFaceALAnnuaireUneAttributionManuelleIntacte() {
        // Arrange
        Role role = attribueALaMain();

        // Act
        annuaire.remplacer(locataire, utilisateur.id(), Set.of(role.id()));

        // Assert
        assertThat(sources()).containsExactly("manuelle");
        assertThat(annuaire.remplacer(locataire, utilisateur.id(), Set.of())).isEmpty();
        assertThat(sources()).containsExactly("manuelle");
    }

    @Test
    void doitGarderFaceALaFederationUneAttributionManuelleIntacte() {
        // Arrange
        Role role = attribueALaMain();

        // Act
        federation.remplacer(locataire, utilisateur.id(), Set.of(role.id()));

        // Assert
        assertThat(sources()).containsExactly("manuelle");
        assertThat(federation.remplacer(locataire, utilisateur.id(), Set.of())).isEmpty();
        assertThat(sources()).containsExactly("manuelle");
    }

    @Test
    void doitPurgerLesDefisLesPlusAnciensDansLaLimiteDuLot() {
        // Arrange
        List<DefiSecondFacteur> echus = List.of(defi(Duration.ofHours(1)), defi(Duration.ofHours(3)), defi(Duration.ofHours(2)));
        echus.forEach(defis::enregistrer);

        // Act
        int retires = defis.supprimerEchus(locataire, INSTANT, 2);

        // Assert
        assertThat(retires).isEqualTo(2);
        assertThat(defis.chargerPourModification(locataire, echus.getFirst().empreinte())).isPresent();
        assertThat(defis.supprimerEchus(locataire, INSTANT, 2)).isOne();
        assertThat(defis.supprimerEchus(locataire, INSTANT, 2)).isZero();
    }

    private record Issues<T>(T premiere, T seconde) {
    }

    /** Joue l'action dans une transaction ouverte, la relance ailleurs (elle doit attendre), puis valide la première. */
    private <T> Issues<T> simultanement(Supplier<T> action) {
        record EnCours<T>(T premiere, CompletableFuture<T> seconde) {
        }
        EnCours<T> enCours = transaction.execute(statut -> {
            T premiere = action.get();
            CompletableFuture<T> seconde = CompletableFuture.supplyAsync(action);
            assertThatExceptionOfType(TimeoutException.class).isThrownBy(() -> seconde.get(500, TimeUnit.MILLISECONDS));
            return new EnCours<>(premiere, seconde);
        });
        return new Issues<>(enCours.premiere(), enCours.seconde().orTimeout(DELAI_SECONDES, TimeUnit.SECONDS).join());
    }

    private Role attribueALaMain() {
        Role role = IdentiteFabrique.role(locataire, "cuisinier", "menu.lire");
        roles.ajouter(role);
        proprietaire().sql("INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id) VALUES (?, ?, ?, ?)")
                .params(locataire.valeur(), UUID.randomUUID(), utilisateur.id().valeur(), role.id().valeur()).update();
        return role;
    }

    private CompteLocal compte() {
        CompteLocal compte = CompteLocal.ouvrir(utilisateur, new CourrielCompte("personne@exemple.qc.ca"));
        comptes.enregistrer(compte);
        return compte;
    }

    private static LienReinitialisation lien(CompteLocal compte) {
        return LienReinitialisation.emettre(compte, empreinte(), INSTANT, Duration.ofMinutes(15));
    }

    private DefiSecondFacteur defi(Duration anciennete) {
        return DefiSecondFacteur.emettre(locataire, empreinte(),
                new DefiSecondFacteur.Porteur(utilisateur.id(), MethodeAuthentification.LOCALE, 0), INSTANT.minus(anciennete));
    }

    private static String empreinte() {
        return (UUID.randomUUID().toString() + UUID.randomUUID()).replace("-", "");
    }

    private List<String> sources() {
        return proprietaire().sql("SELECT source FROM identite.attribution WHERE locataire_id = ? AND utilisateur_id = ?")
                .params(locataire.valeur(), utilisateur.id().valeur()).query(String.class).list();
    }
}
