package ca.vinaitsolution.vinafoodservice.configuration.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.ContenuProfilCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.CreerProfilCompositionCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.DefinirTableauDeBordCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.ModifierProfilCompositionCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.RetirerProfilCompositionCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.CreerProfilCompositionGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.DefinirTableauDeBordGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.ModifierProfilCompositionGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.RetirerProfilCompositionGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.LireTableauDeBordRequete;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire.LireTableauDeBordGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.service.AdmissionProfils;
import ca.vinaitsolution.vinafoodservice.configuration.application.service.CompositionDuProfil;
import ca.vinaitsolution.vinafoodservice.configuration.application.validator.ProfilCompositionValidation;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.CompositionRetenueVue;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.ProfilCompositionVue;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.TableauDeBordVue;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ProfilComposition;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.ProfilCompositionIntrouvable;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.IndicateurTableau;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ProfilCompositionId;
import ca.vinaitsolution.vinafoodservice.configuration.doublure.ProfilsCompositionMemoire;
import ca.vinaitsolution.vinafoodservice.configuration.doublure.RolesFixes;
import ca.vinaitsolution.vinafoodservice.configuration.doublure.TableauDeBordMemoire;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Profils du tableau de bord (VF-52, EF-60, ADR 0180) : création, remplacement sur la version lue, retrait, validation par champ,
 * composition retenue pour une personne selon ses rôles.
 */
class ProfilsCompositionTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-20T15:00:00Z");
    private static final Acteur ADMIN = new Acteur("admin-1");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ProfilsCompositionMemoire profils = new ProfilsCompositionMemoire();
    private final TableauDeBordMemoire tableaux = new TableauDeBordMemoire();
    private final RolesFixes roles = new RolesFixes();
    private final UUID chef = roles.role("Chef de cuisine");
    private final UUID direction = roles.role("Direction");
    private final AtomicInteger sequence = new AtomicInteger();
    private final CreerProfilCompositionGestionnaire creation = new CreerProfilCompositionGestionnaire(profils, new AdmissionProfils(roles),
            new CreerProfilCompositionGestionnaire.Services(() -> new UUID(0, sequence.incrementAndGet()), horloge(MAINTENANT)));
    private final ModifierProfilCompositionGestionnaire modification = new ModifierProfilCompositionGestionnaire(profils,
            new AdmissionProfils(roles), horloge(MAINTENANT.plusSeconds(60)));

    private static Horloge horloge(Instant instant) {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return instant;
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.ofInstant(instant, ZoneOffset.UTC);
            }
        };
    }

    private static ContenuProfilCommande contenu(String nom, Integer priorite, List<String> roles, List<String> indicateurs) {
        return new ContenuProfilCommande(nom, Optional.ofNullable(priorite), roles, indicateurs);
    }

    private ProfilCompositionId creer(String nom, int priorite, UUID role, String... indicateurs) {
        return creation.traiter(new CreerProfilCompositionCommande(locataire, contenu(nom, priorite, List.of(role.toString()),
                List.of(indicateurs)), ADMIN));
    }

    @Test
    void doitCreerUnProfilALaVersionInitiale() {
        // Act
        ProfilCompositionId id = creation.traiter(new CreerProfilCompositionCommande(locataire, contenu("  Terrain ", 3,
                List.of(chef.toString()), List.of("PRESENCES_PREVUES", "BUDGET")), ADMIN));

        // Assert
        assertThat(profils.charger(locataire, id)).get().satisfies(profil -> {
            assertThat(profil.contenu().nom()).isEqualTo("Terrain");
            assertThat(profil.contenu().priorite()).isEqualTo(3);
            assertThat(profil.contenu().roles()).containsExactly(chef);
            assertThat(profil.contenu().indicateurs()).containsExactly(IndicateurTableau.PRESENCES_PREVUES, IndicateurTableau.BUDGET);
            assertThat(profil.revision().version()).isEqualTo(VersionAgregat.INITIALE);
            assertThat(profil.revision().auteur()).contains(ADMIN);
            assertThat(profil.revision().le()).isEqualTo(MAINTENANT);
        });
    }

    @Test
    void doitRapporterToutesLesErreursParChamp() {
        // Arrange
        creer("Direction", 1, direction, "BUDGET");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(new CreerProfilCompositionCommande(locataire,
                        contenu(" ", 0, List.of("pas-un-uuid", direction.toString(), chef.toString(), chef.toString(), UUID.randomUUID().toString()),
                                List.of("INCONNU")), ADMIN)))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST).containsExactly(
                        new ErreurChamp("nom", ProfilCompositionValidation.NOM_INVALIDE),
                        new ErreurChamp("priorite", ProfilCompositionValidation.PRIORITE_INVALIDE),
                        new ErreurChamp("roles[0]", ProfilCompositionValidation.ROLE_INCONNU),
                        new ErreurChamp("roles[1]", ProfilCompositionValidation.ROLE_DEJA_RATTACHE),
                        new ErreurChamp("roles[3]", ProfilCompositionValidation.ROLE_EN_DOUBLE),
                        new ErreurChamp("roles[4]", ProfilCompositionValidation.ROLE_INCONNU),
                        new ErreurChamp("indicateurs", "configuration.tableau.indicateur-inconnu"));
    }

    @Test
    void doitRefuserUnePrioriteAbsenteEtTropDeRoles() {
        // Arrange
        List<String> nombreux = Collections.nCopies(51, chef.toString());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(new CreerProfilCompositionCommande(locataire,
                        new ContenuProfilCommande(null, null, nombreux, null), ADMIN)))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST).containsExactly(
                        new ErreurChamp("nom", ProfilCompositionValidation.NOM_INVALIDE),
                        new ErreurChamp("priorite", ProfilCompositionValidation.PRIORITE_INVALIDE),
                        new ErreurChamp("roles", ProfilCompositionValidation.ROLES_TROP_NOMBREUX),
                        new ErreurChamp("indicateurs", "configuration.tableau.nombre-invalide"));
    }

    @Test
    void doitRemplacerDesValeursNullesDeLaDemande() {
        // Act
        ContenuProfilCommande demande = new ContenuProfilCommande("Terrain", Optional.of(1), java.util.Arrays.asList((String) null),
                java.util.Arrays.asList((String) null));

        // Assert
        assertThat(demande.roles()).containsExactly("");
        assertThat(demande.indicateurs()).containsExactly("");
    }

    @Test
    void doitLireUneDemandeSansContenuCommeUnProfilVide() {
        // Act
        ContenuProfilCommande demande = new ContenuProfilCommande(null, null, null, null);

        // Assert
        assertThat(demande).isEqualTo(new ContenuProfilCommande("", Optional.empty(), List.of(), List.of()));
    }

    @Test
    void doitRefuserAuRemplacementUnRoleDejaRattacheAUnAutreProfil() {
        // Arrange
        ProfilCompositionId terrain = creer("Terrain", 1, chef, "PRESENCES_PREVUES");
        creer("Direction", 2, direction, "BUDGET");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> modification.traiter(new ModifierProfilCompositionCommande(
                        locataire, terrain, VersionAgregat.INITIALE, contenu("Terrain", 1, List.of(chef.toString(), direction.toString()),
                        List.of("ALERTES")), ADMIN)))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("roles[1]", ProfilCompositionValidation.ROLE_DEJA_RATTACHE));
    }

    @Test
    void doitRefuserUnProfilDeTrop() {
        // Arrange
        IntStream.range(0, ProfilComposition.MAXIMUM).forEach(rang -> creation.traiter(new CreerProfilCompositionCommande(locataire,
                contenu("Profil " + rang, 1, List.of(), List.of("ALERTES")), ADMIN)));

        // Act & Assert
        assertThatExceptionOfType(RegleMetierViolee.class).isThrownBy(() -> creer("Profil de trop", 1, chef, "ALERTES"))
                .extracting(RegleMetierViolee::code).isEqualTo(CreerProfilCompositionGestionnaire.TROP_DE_PROFILS);
    }

    @Test
    void doitRemplacerSurLaVersionLueEnGardantSesPropresRoles() {
        // Arrange
        ProfilCompositionId id = creer("Terrain", 1, chef, "PRESENCES_PREVUES");

        // Act
        VersionAgregat version = modification.traiter(new ModifierProfilCompositionCommande(locataire, id, VersionAgregat.INITIALE,
                contenu("Terrain", 4, List.of(chef.toString()), List.of("ALERTES", "BUDGET")), new Acteur("admin-2")));

        // Assert
        assertThat(version).isEqualTo(new VersionAgregat(1));
        assertThat(profils.charger(locataire, id)).get().satisfies(profil -> {
            assertThat(profil.contenu().priorite()).isEqualTo(4);
            assertThat(profil.contenu().indicateurs()).containsExactly(IndicateurTableau.ALERTES, IndicateurTableau.BUDGET);
            assertThat(profil.revision().auteur()).contains(new Acteur("admin-2"));
        });
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionDepasseeOuUnProfilInconnu() {
        // Arrange
        ProfilCompositionId id = creer("Terrain", 1, chef, "PRESENCES_PREVUES");
        ContenuProfilCommande demande = contenu("Terrain", 1, List.of(), List.of("ALERTES"));

        // Act
        List<Throwable> refus = List.of(catchThrowable(() -> modification.traiter(new ModifierProfilCompositionCommande(locataire, id,
                new VersionAgregat(7), demande, ADMIN))), catchThrowable(() -> modification.traiter(new ModifierProfilCompositionCommande(
                new LocataireId(UUID.randomUUID()), id, VersionAgregat.INITIALE, demande, ADMIN))));

        // Assert
        assertThat(refus.get(0)).isInstanceOf(ModificationConcurrente.class);
        assertThat(refus.get(1)).isInstanceOf(ProfilCompositionIntrouvable.class);
    }

    @Test
    void doitRetirerUnProfilDuTenantSeulement() {
        // Arrange
        ProfilCompositionId id = creer("Terrain", 1, chef, "PRESENCES_PREVUES");
        RetirerProfilCompositionGestionnaire retrait = new RetirerProfilCompositionGestionnaire(profils);

        // Act
        Throwable ailleurs = catchThrowable(() -> retrait.traiter(new RetirerProfilCompositionCommande(new LocataireId(UUID.randomUUID()),
                id, ADMIN)));

        // Assert
        assertThat(ailleurs).isInstanceOf(ProfilCompositionIntrouvable.class);
        assertThat(profils.tous(locataire)).hasSize(1);
    }

    @Test
    void doitRetirerUnProfilDuTenant() {
        // Arrange
        ProfilCompositionId id = creer("Terrain", 1, chef, "PRESENCES_PREVUES");

        // Act
        new RetirerProfilCompositionGestionnaire(profils).traiter(new RetirerProfilCompositionCommande(locataire, id, ADMIN));

        // Assert
        assertThat(profils.tous(locataire)).isEmpty();
    }

    @Test
    void doitComposerLeTableauDuProfilDeSesRolesSinonCeluiDuTenantSinonCeluiDuCode() {
        // Arrange
        creer("Terrain", 5, chef, "PRESENCES_PREVUES");
        creer("Direction", 1, direction, "BUDGET", "PERTES");
        roles.attribues.put("chef-et-directrice", Set.of(chef, direction));
        roles.attribues.put("chef-1", Set.of(chef));
        CompositionDuProfil compositions = new CompositionDuProfil(profils, tableaux, roles);

        // Act
        List<CompositionRetenueVue> retenues = Stream.of("chef-et-directrice", "chef-1", "sans-role")
                .map(sujet -> compositions.de(locataire, new Acteur(sujet))).toList();

        // Assert
        assertThat(retenues).containsExactly(
                new CompositionRetenueVue(Optional.of("Direction"), List.of(IndicateurTableau.BUDGET, IndicateurTableau.PERTES)),
                new CompositionRetenueVue(Optional.of("Terrain"), List.of(IndicateurTableau.PRESENCES_PREVUES)),
                new CompositionRetenueVue(Optional.empty(), IndicateurTableau.parDefaut()));
    }

    @Test
    void doitComposerLeTableauDuTenantPourQuiNeRelevantDAucunProfil() {
        // Arrange
        creer("Terrain", 5, chef, "PRESENCES_PREVUES");
        new DefinirTableauDeBordGestionnaire(tableaux).traiter(new DefinirTableauDeBordCommande(locataire, List.of("ALERTES"), ADMIN));

        // Act
        CompositionRetenueVue tenant = new CompositionDuProfil(profils, tableaux, roles).de(locataire, new Acteur("sans-role"));

        // Assert
        assertThat(tenant).isEqualTo(new CompositionRetenueVue(Optional.empty(), List.of(IndicateurTableau.ALERTES)));
    }

    @Test
    void doitLireLesProfilsDansLOrdreDeChoixEtLesRolesDuTenant() {
        // Arrange
        ProfilCompositionId terrain = creer("Terrain", 5, chef, "PRESENCES_PREVUES");
        ProfilCompositionId directionId = creer("Direction", 1, direction, "BUDGET");

        // Act
        Optional<TableauDeBordVue> vue = new LireTableauDeBordGestionnaire(tableaux, profils, roles)
                .traiter(new LireTableauDeBordRequete(locataire));

        // Assert
        assertThat(vue).get().satisfies(tableau -> {
            assertThat(tableau.profils().profils()).extracting(ProfilCompositionVue::id)
                    .containsExactly(directionId.valeur(), terrain.valeur());
            assertThat(tableau.profils().profils().getFirst()).isEqualTo(new ProfilCompositionVue(directionId.valeur(), "Direction", 1,
                    List.of(direction), List.of("BUDGET"), 0));
            assertThat(tableau.profils().roles()).hasSize(2);
        });
    }
}
