package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.port.FournisseursIdentite;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.FournisseurIdentiteVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.LierRolesGroupeCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierGroupeProvisionneCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierGroupeProvisionneCommande.Nature;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierGroupeProvisionneCommande.Operation;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierUtilisateurProvisionneCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierUtilisateurProvisionneCommande.Changements;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ProvisionnerGroupeCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ProvisionnerUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerGroupeProvisionneCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerUtilisateurProvisionneCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.LierRolesGroupeGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ModifierGroupeProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ModifierUtilisateurProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ProvisionnerGroupeGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ProvisionnerUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerGroupeProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerUtilisateurProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.service.DepotsProvisionnement;
import ca.vinaitsolution.vinafoodservice.identite.application.service.MembresProvisionnes;
import ca.vinaitsolution.vinafoodservice.identite.application.service.RecalculRolesProvisionnes;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AutoAttributionInterdite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CompteProvisionneIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.TropDeMembresGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.FournisseurNonConfigure;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.GroupeProvisionneIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.PlafondLicencesAtteint;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.RoleIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomUtilisateurScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.ReferenceExterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ProvisionnementMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.RattachementMemoire;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Provisionnement SCIM des comptes et des groupes, rôles de fédération (ENF-08, ENF-09, ADR 0111), contre les doublures. */
class ProvisionnementTest {

    private static final Acteur SCIM = new Acteur("scim");
    private static final Acteur ADMINISTRATRICE = new Acteur("administratrice");
    private static final String EMETTEUR = "https://login.exemple.test/tenant/v2.0";
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final IdentiteMemoire identite = new IdentiteMemoire();
    private final ProvisionnementMemoire memoire = new ProvisionnementMemoire();
    private final RattachementMemoire rattachements = new RattachementMemoire();
    private final List<UUID> generes = new ArrayList<>();
    private Optional<FournisseurIdentiteVue> fournisseur = Optional.of(new FournisseurIdentiteVue(locataire, EMETTEUR, "client", "api",
            EMETTEUR + "/cles", "oid", "e"));
    private Optional<Integer> plafond = Optional.empty();
    private final FournisseursIdentite fournisseurs = new FournisseursIdentite() {
        @Override
        public Optional<FournisseurIdentiteVue> actifParEmetteur(String emetteur) {
            return Optional.empty();
        }

        @Override
        public Optional<FournisseurIdentiteVue> actifDuLocataire(LocataireId tenant) {
            return fournisseur;
        }
    };
    private final DepotsProvisionnement depots = new DepotsProvisionnement(identite, memoire);
    private final RecalculRolesProvisionnes recalcul = new RecalculRolesProvisionnes(memoire, memoire);
    private final MembresProvisionnes membres = new MembresProvisionnes(memoire);
    private final ProvisionnerUtilisateurGestionnaire provisionner = new ProvisionnerUtilisateurGestionnaire(depots, rattachements,
            fournisseurs, new ProvisionnerUtilisateurGestionnaire.Ressources(this::identifiant, tenant -> plafond));
    private final ModifierUtilisateurProvisionneGestionnaire modifier = new ModifierUtilisateurProvisionneGestionnaire(depots,
            tenant -> plafond);
    private final RetirerUtilisateurProvisionneGestionnaire retirer = new RetirerUtilisateurProvisionneGestionnaire(depots, recalcul);
    private final ProvisionnerGroupeGestionnaire groupe = new ProvisionnerGroupeGestionnaire(memoire, membres, this::identifiant);
    private final ModifierGroupeProvisionneGestionnaire modifierGroupe = new ModifierGroupeProvisionneGestionnaire(memoire, membres,
            recalcul);
    private final RetirerGroupeProvisionneGestionnaire retirerGroupe = new RetirerGroupeProvisionneGestionnaire(memoire, recalcul);
    private boolean administrateurInitial;
    private final RegistreLocataires registre = new RegistreLocataires() {
        @Override
        public boolean estActif(LocataireId tenant) {
            return true;
        }

        @Override
        public boolean estAdministrateurInitial(LocataireId tenant, String sujet) {
            return administrateurInitial;
        }
    };
    private final LierRolesGroupeGestionnaire lier = new LierRolesGroupeGestionnaire(memoire, identite, recalcul,
            new LierRolesGroupeGestionnaire.SeparationPouvoirs(identite, registre));

    private UUID identifiant() {
        UUID nouveau = UUID.randomUUID();
        generes.add(nouveau);
        return nouveau;
    }

    private UtilisateurId compte(String nom) {
        return provisionner.traiter(new ProvisionnerUtilisateurCommande(locataire, nom, "Nom " + nom, "oid-" + nom, true, SCIM));
    }

    private GroupeProvisionneId groupe(String nom, UtilisateurId... membresDuGroupe) {
        return groupe.traiter(new ProvisionnerGroupeCommande(locataire, nom, null,
                List.of(membresDuGroupe).stream().map(UtilisateurId::valeur).toList(), SCIM));
    }

    private RoleId role(String code) {
        Role role = IdentiteFabrique.role(locataire, code, "menu.lire");
        identite.ajouter(role);
        return role.id();
    }

    private void lier(GroupeProvisionneId groupeId, RoleId... roles) {
        lier.traiter(new LierRolesGroupeCommande(locataire, ADMINISTRATRICE, groupeId, List.of(roles).stream().map(RoleId::valeur).toList()));
    }

    private void modifierGroupe(GroupeProvisionneId groupeId, Operation operation) {
        modifierGroupe.traiter(new ModifierGroupeProvisionneCommande(locataire, groupeId, List.of(operation), SCIM));
    }

    private static Operation membres(Nature nature, UtilisateurId... utilisateurs) {
        return new Operation(nature, List.of(utilisateurs).stream().map(UtilisateurId::valeur).toList(), null);
    }

    @Test
    void doitProvisionnerUnCompteRattacheAuFournisseurActifEtSansRole() {
        // Act
        UtilisateurId id = compte("jtremblay@exemple.test");

        // Assert
        Utilisateur utilisateur = identite.charger(locataire, id).orElseThrow();
        assertThat(utilisateur.identite().sujet().valeur()).isEqualTo(id.valeur().toString()).doesNotContain("jtremblay");
        assertThat(utilisateur.estActif()).isTrue();
        assertThat(memoire.charger(locataire, id)).contains(new CompteProvisionne(id, locataire,
                new NomUtilisateurScim("jtremblay@exemple.test"), new IdentifiantExterneScim("oid-jtremblay@exemple.test")));
        assertThat(rattachements.parReference(locataire, new ReferenceExterne(EMETTEUR, "oid-jtremblay@exemple.test"))).isPresent();
        assertThat(memoire.rolesFederes(locataire, id)).isEmpty();
    }

    @Test
    void doitProvisionnerUnCompteInactifSansPrendreDeLicence() {
        // Arrange
        plafond = Optional.of(0);

        // Act
        UtilisateurId id = provisionner.traiter(new ProvisionnerUtilisateurCommande(locataire, "inactif", "Inactif", "oid-i", false, SCIM));

        // Assert
        assertThat(identite.charger(locataire, id).orElseThrow().estActif()).isFalse();
    }

    @Test
    void doitRefuserUnCompteActifAuDelaDuPlafondDeLicences() {
        // Arrange
        plafond = Optional.of(0);
        ProvisionnerUtilisateurCommande commande = new ProvisionnerUtilisateurCommande(locataire, "jtremblay", "Jeanne", "oid-j", true, SCIM);

        // Act & Assert
        assertThatExceptionOfType(PlafondLicencesAtteint.class).isThrownBy(() -> provisionner.traiter(commande));
    }

    @Test
    void doitSignalerChaqueChampInvalideDuCompte() {
        // Arrange
        ProvisionnerUtilisateurCommande commande = new ProvisionnerUtilisateurCommande(locataire, "deux mots", " ", null, true, SCIM);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> provisionner.traiter(commande))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ)
                        .contains("userName", "externalId"));
    }

    @Test
    void doitRefuserLeProvisionnementSansFournisseurActif() {
        // Arrange
        fournisseur = Optional.empty();
        ProvisionnerUtilisateurCommande commande = new ProvisionnerUtilisateurCommande(locataire, "jtremblay", "Jeanne", "oid-j", true, SCIM);

        // Act & Assert
        assertThatExceptionOfType(FournisseurNonConfigure.class).isThrownBy(() -> provisionner.traiter(commande));
    }

    @Test
    void doitRenommerEtDesactiverUnCompteSansChangerSonSujet() {
        // Arrange
        UtilisateurId id = compte("jtremblay");

        // Act
        modifier.traiter(new ModifierUtilisateurProvisionneCommande(locataire, id, new Changements("jeanne.tremblay", "Jeanne T.", false),
                SCIM));

        // Assert
        Utilisateur utilisateur = identite.charger(locataire, id).orElseThrow();
        assertThat(utilisateur.identite().sujet().valeur()).isEqualTo(id.valeur().toString());
        assertThat(utilisateur.identite().nom().valeur()).isEqualTo("Jeanne T.");
        assertThat(utilisateur.estActif()).isFalse();
        assertThat(memoire.charger(locataire, id).orElseThrow().nomUtilisateur().valeur()).isEqualTo("jeanne.tremblay");
    }

    @Test
    void doitReactiverUnCompteDansLaLimiteDesLicences() {
        // Arrange
        UtilisateurId id = compte("jtremblay");
        modifier.traiter(new ModifierUtilisateurProvisionneCommande(locataire, id, new Changements(null, null, false), SCIM));
        plafond = Optional.of(1);

        // Act
        modifier.traiter(new ModifierUtilisateurProvisionneCommande(locataire, id, new Changements("jtremblay", null, true), SCIM));

        // Assert
        assertThat(identite.charger(locataire, id).orElseThrow().estActif()).isTrue();
        assertThat(memoire.charger(locataire, id).orElseThrow().nomUtilisateur().valeur()).isEqualTo("jtremblay");
    }

    @Test
    void doitRenommerSansToucherALEtat() {
        // Arrange
        UtilisateurId id = compte("jtremblay");

        // Act
        modifier.traiter(new ModifierUtilisateurProvisionneCommande(locataire, id, new Changements(null, "Jeanne", null), SCIM));

        // Assert
        Utilisateur utilisateur = identite.charger(locataire, id).orElseThrow();
        assertThat(utilisateur.estActif()).isTrue();
        assertThat(utilisateur.identite().nom().valeur()).isEqualTo("Jeanne");
    }

    @Test
    void doitAccepterUnEtatInchangeQueSCIMRejoue() {
        // Arrange
        UtilisateurId id = compte("jtremblay");

        // Act
        modifier.traiter(new ModifierUtilisateurProvisionneCommande(locataire, id, new Changements(null, null, true), SCIM));

        // Assert
        assertThat(identite.charger(locataire, id).orElseThrow().estActif()).isTrue();
    }

    @Test
    void doitRefuserDeReactiverAuDelaDuPlafond() {
        // Arrange
        UtilisateurId id = compte("jtremblay");
        modifier.traiter(new ModifierUtilisateurProvisionneCommande(locataire, id, new Changements(null, null, false), SCIM));
        compte("pgagnon");
        plafond = Optional.of(1);
        ModifierUtilisateurProvisionneCommande commande = new ModifierUtilisateurProvisionneCommande(locataire, id,
                new Changements(null, null, true), SCIM);

        // Act & Assert
        assertThatExceptionOfType(PlafondLicencesAtteint.class).isThrownBy(() -> modifier.traiter(commande));
    }

    @Test
    void doitRefuserUnChangementInvalide() {
        // Arrange
        UtilisateurId id = compte("jtremblay");
        ModifierUtilisateurProvisionneCommande commande = new ModifierUtilisateurProvisionneCommande(locataire, id,
                new Changements("deux mots", " ", null), SCIM);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> modifier.traiter(commande));
    }

    @Test
    void doitRefuserDeModifierUnCompteNonProvisionne() {
        // Arrange
        Utilisateur manuel = IdentiteFabrique.utilisateur(locataire, "manuel");
        identite.ajouter(manuel);
        ModifierUtilisateurProvisionneCommande commande = new ModifierUtilisateurProvisionneCommande(locataire, manuel.id(),
                new Changements(null, null, false), SCIM);

        // Act & Assert
        assertThatExceptionOfType(CompteProvisionneIntrouvable.class).isThrownBy(() -> modifier.traiter(commande));
    }

    @Test
    void doitRefuserDeModifierUnCompteDontLUtilisateurAManque() {
        // Arrange
        UtilisateurId fantome = new UtilisateurId(UUID.randomUUID());
        memoire.ajouter(new CompteProvisionne(fantome, locataire, new NomUtilisateurScim("fantome"), new IdentifiantExterneScim("oid-f")));
        ModifierUtilisateurProvisionneCommande commande = new ModifierUtilisateurProvisionneCommande(locataire, fantome,
                new Changements(null, null, false), SCIM);

        // Act & Assert
        assertThatExceptionOfType(CompteProvisionneIntrouvable.class).isThrownBy(() -> modifier.traiter(commande));
    }

    @Test
    void doitDesactiverEtRetirerDesGroupesUnCompteSupprime() {
        // Arrange
        UtilisateurId id = compte("jtremblay");
        GroupeProvisionneId cuisiniers = groupe("Cuisiniers", id);
        lier(cuisiniers, role("cuisinier"));

        // Act
        retirer.traiter(new RetirerUtilisateurProvisionneCommande(locataire, id, SCIM));

        // Assert
        assertThat(identite.charger(locataire, id).orElseThrow().estActif()).isFalse();
        assertThat(memoire.charger(locataire, id)).isEmpty();
        assertThat(memoire.rolesFederes(locataire, id)).isEmpty();
        assertThat(memoire.charger(locataire, cuisiniers).orElseThrow().membres()).isEmpty();
    }

    @Test
    void doitRetirerUnCompteDejaDesactiveEtRefuserUnInconnu() {
        // Arrange
        UtilisateurId id = compte("jtremblay");
        modifier.traiter(new ModifierUtilisateurProvisionneCommande(locataire, id, new Changements(null, null, false), SCIM));
        retirer.traiter(new RetirerUtilisateurProvisionneCommande(locataire, id, SCIM));
        RetirerUtilisateurProvisionneCommande encore = new RetirerUtilisateurProvisionneCommande(locataire, id, SCIM);

        // Act & Assert
        assertThatExceptionOfType(CompteProvisionneIntrouvable.class).isThrownBy(() -> retirer.traiter(encore));
    }

    @Test
    void doitDonnerAuxMembresLesRolesLiesAuGroupe() {
        // Arrange
        UtilisateurId jeanne = compte("jtremblay");
        GroupeProvisionneId cuisiniers = groupe("Cuisiniers", jeanne);
        RoleId cuisinier = role("cuisinier");

        // Act
        lier(cuisiniers, cuisinier);

        // Assert
        assertThat(memoire.rolesFederes(locataire, jeanne)).containsExactly(cuisinier);
    }

    @Test
    void doitRecalculerLesRolesAChaqueChangementDeMembres() {
        // Arrange
        UtilisateurId jeanne = compte("jtremblay");
        UtilisateurId paul = compte("pgagnon");
        GroupeProvisionneId cuisiniers = groupe("Cuisiniers", jeanne);
        RoleId cuisinier = role("cuisinier");
        lier(cuisiniers, cuisinier);
        modifierGroupe(cuisiniers, membres(Nature.AJOUTER_MEMBRES, paul));
        modifierGroupe(cuisiniers, membres(Nature.RETIRER_MEMBRES, jeanne));

        // Act
        modifierGroupe(cuisiniers, membres(Nature.REMPLACER_MEMBRES, jeanne));

        // Assert
        assertThat(memoire.rolesFederes(locataire, jeanne)).containsExactly(cuisinier);
        assertThat(memoire.rolesFederes(locataire, paul)).isEmpty();
    }

    @Test
    void doitRenommerLeGroupeEtChangerPuisEffacerSonIdentifiantExterne() {
        // Arrange
        GroupeProvisionneId cuisiniers = groupe("Cuisiniers");
        modifierGroupe(cuisiniers, new Operation(Nature.RENOMMER, List.of(), "Chefs"));
        modifierGroupe(cuisiniers, new Operation(Nature.CHANGER_IDENTIFIANT_EXTERNE, List.of(), "g-1"));
        GroupeProvisionne avecExterne = memoire.charger(locataire, cuisiniers).orElseThrow();

        // Act
        modifierGroupe(cuisiniers, new Operation(Nature.CHANGER_IDENTIFIANT_EXTERNE, List.of(), null));

        // Assert
        assertThat(avecExterne.description().identifiantExterne()).contains(new IdentifiantExterneScim("g-1"));
        GroupeProvisionne relu = memoire.charger(locataire, cuisiniers).orElseThrow();
        assertThat(relu.description().nom().valeur()).isEqualTo("Chefs");
        assertThat(relu.description().identifiantExterne()).isEmpty();
    }

    @Test
    void doitCreerUnGroupeAvecSonIdentifiantExterne() {
        // Act
        GroupeProvisionneId id = groupe.traiter(new ProvisionnerGroupeCommande(locataire, "Commis", "g-2", List.of(), SCIM));

        // Assert
        assertThat(memoire.charger(locataire, id).orElseThrow().description().identifiantExterne())
                .contains(new IdentifiantExterneScim("g-2"));
        assertThat(generes).contains(id.valeur());
    }

    @Test
    void doitRefuserUnGroupeAuNomOuALIdentifiantInvalide() {
        // Arrange
        ProvisionnerGroupeCommande commande = new ProvisionnerGroupeCommande(locataire, " ", "deux mots", List.of(), SCIM);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> groupe.traiter(commande))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ)
                        .containsExactly("displayName", "externalId"));
    }

    @Test
    void doitRefuserUnMembreQuiNEstPasUnCompteProvisionne() {
        // Arrange
        Utilisateur manuel = IdentiteFabrique.utilisateur(locataire, "manuel");
        identite.ajouter(manuel);
        ProvisionnerGroupeCommande commande = new ProvisionnerGroupeCommande(locataire, "Cuisiniers", null,
                List.of(manuel.id().valeur()), SCIM);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> groupe.traiter(commande))
                .satisfies(erreur -> assertThat(erreur.erreurs())
                        .containsExactly(new ErreurChamp(MembresProvisionnes.CHAMP, MembresProvisionnes.INCONNU)));
    }

    @Test
    void doitRetirerLesRolesDesMembresDUnGroupeSupprime() {
        // Arrange
        UtilisateurId jeanne = compte("jtremblay");
        GroupeProvisionneId cuisiniers = groupe("Cuisiniers", jeanne);
        lier(cuisiniers, role("cuisinier"));

        // Act
        retirerGroupe.traiter(new RetirerGroupeProvisionneCommande(locataire, cuisiniers, SCIM));

        // Assert
        assertThat(memoire.charger(locataire, cuisiniers)).isEmpty();
        assertThat(memoire.rolesFederes(locataire, jeanne)).isEmpty();
    }

    @Test
    void doitRefuserDeModifierUnGroupeInconnu() {
        // Arrange
        ModifierGroupeProvisionneCommande modification = new ModifierGroupeProvisionneCommande(locataire,
                new GroupeProvisionneId(UUID.randomUUID()), List.of(), SCIM);

        // Act & Assert
        assertThatExceptionOfType(GroupeProvisionneIntrouvable.class).isThrownBy(() -> modifierGroupe.traiter(modification));
    }

    @Test
    void doitRefuserDeRetirerUnGroupeInconnu() {
        // Arrange
        RetirerGroupeProvisionneCommande retrait = new RetirerGroupeProvisionneCommande(locataire, new GroupeProvisionneId(UUID.randomUUID()),
                SCIM);

        // Act & Assert
        assertThatExceptionOfType(GroupeProvisionneIntrouvable.class).isThrownBy(() -> retirerGroupe.traiter(retrait));
    }

    /** Sujet du compte provisionné : celui que porte sa session. */
    private Acteur acteur(UtilisateurId utilisateur) {
        return new Acteur(identite.charger(locataire, utilisateur).orElseThrow().identite().sujet().valeur());
    }

    @Test
    void doitRefuserUnGroupeDePlusDeDixMilleMembresAvantDeLesChercher() {
        // Arrange
        List<UUID> inconnus = Stream.generate(UUID::randomUUID).limit(10_001).toList();
        ProvisionnerGroupeCommande commande = new ProvisionnerGroupeCommande(locataire, "Tous", null, inconnus, SCIM);

        // Act & Assert
        assertThatExceptionOfType(TropDeMembresGroupe.class).isThrownBy(() -> groupe.traiter(commande));
    }

    @Test
    void doitRefuserQuUnMembreDuGroupeEnChangeLesRoles() {
        // Arrange
        UtilisateurId jeanne = compte("jtremblay");
        RoleId administrateur = role("administrateur");
        LierRolesGroupeCommande versSoi = new LierRolesGroupeCommande(locataire, acteur(jeanne), groupe("Administration", jeanne),
                List.of(administrateur.valeur()));

        // Act & Assert
        assertThatExceptionOfType(AutoAttributionInterdite.class).isThrownBy(() -> lier.traiter(versSoi));
    }

    @Test
    void doitAdmettreQuUnMembreLieLesRolesDeSonGroupeAuDemarrageDuTenant() {
        // Arrange
        administrateurInitial = true;
        UtilisateurId jeanne = compte("jtremblay");
        RoleId administrateur = role("administrateur");
        GroupeProvisionneId administration = groupe("Administration", jeanne);

        // Act
        lier.traiter(new LierRolesGroupeCommande(locataire, acteur(jeanne), administration, List.of(administrateur.valeur())));

        // Assert
        assertThat(memoire.charger(locataire, administration).orElseThrow().roles()).containsExactly(administrateur);
    }

    @Test
    void doitRefuserAuMembreAdministrateurInitialDesQuUnAutreUtilisateurEstActif() {
        // Arrange
        administrateurInitial = true;
        UtilisateurId jeanne = compte("jtremblay");
        compte("lgagnon");
        RoleId administrateur = role("administrateur");
        LierRolesGroupeCommande versSoi = new LierRolesGroupeCommande(locataire, acteur(jeanne), groupe("Administration", jeanne),
                List.of(administrateur.valeur()));

        // Act & Assert
        assertThatExceptionOfType(AutoAttributionInterdite.class).isThrownBy(() -> lier.traiter(versSoi));
    }

    @Test
    void doitRefuserDeLierDesRolesAUnGroupeInconnu() {
        // Arrange
        LierRolesGroupeCommande liaison = new LierRolesGroupeCommande(locataire, ADMINISTRATRICE, new GroupeProvisionneId(UUID.randomUUID()), List.of());

        // Act & Assert
        assertThatExceptionOfType(GroupeProvisionneIntrouvable.class).isThrownBy(() -> lier.traiter(liaison));
    }

    @Test
    void doitRefuserDeLierUnRoleInconnu() {
        // Arrange
        LierRolesGroupeCommande inconnu = new LierRolesGroupeCommande(locataire, ADMINISTRATRICE, groupe("Cuisiniers"), List.of(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(RoleIntrouvable.class).isThrownBy(() -> lier.traiter(inconnu));
    }

    @Test
    void doitRefuserUnRoleAbsentDeLaListe() {
        // Arrange
        List<UUID> avecAbsent = new ArrayList<>();
        avecAbsent.add(null);
        LierRolesGroupeCommande absent = new LierRolesGroupeCommande(locataire, ADMINISTRATRICE, groupe("Cuisiniers"), avecAbsent);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> lier.traiter(absent));
    }

    @Test
    void doitRefuserUneListeDeRolesAbsente() {
        // Arrange
        LierRolesGroupeCommande sansListe = new LierRolesGroupeCommande(locataire, ADMINISTRATRICE, groupe("Cuisiniers"), null);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> lier.traiter(sansListe));
    }

    @Test
    void doitGarderLesRolesDesAutresGroupesDuMembre() {
        // Arrange
        UtilisateurId jeanne = compte("jtremblay");
        RoleId cuisinier = role("cuisinier");
        RoleId commis = role("commis");
        lier(groupe("Cuisiniers", jeanne), cuisinier);
        GroupeProvisionneId commisGroupe = groupe("Commis", jeanne);
        lier(commisGroupe, commis);

        // Act
        lier(commisGroupe);

        // Assert
        assertThat(memoire.rolesFederes(locataire, jeanne)).isEqualTo(Set.of(cuisinier));
    }
}
