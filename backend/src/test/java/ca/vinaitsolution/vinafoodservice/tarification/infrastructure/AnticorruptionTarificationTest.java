package ca.vinaitsolution.vinafoodservice.tarification.infrastructure;

import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleRepertorieVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneFichierVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferenceVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ErreurLigne;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.LigneSaisie;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.catalogue.adaptateur.ArticlesTarificationAdaptateur;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.integration.adaptateur.FichiersListePrixAdaptateur;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.organisation.adaptateur.ReferencesTarificationAdaptateur;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.portee.adaptateur.PorteeTarificationAdaptateur;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** Couches anticorruption de la tarification (VF-03) : portée, organisation, catalogue et fichiers, sans type étranger qui traverse. */
class AnticorruptionTarificationTest {

    private static final LocataireId LOCATAIRE = TarificationFabrique.locataire();

    @Test
    void doitOuvrirLaPorteeSurToutLeTenantSeulement() {
        // Arrange
        List<PorteeTarificationAdaptateur> portees = List.of(new PorteeTarificationAdaptateur(permission -> Optional.empty()),
                new PorteeTarificationAdaptateur(permission -> Optional.of(Set.of(UUID.randomUUID()))),
                new PorteeTarificationAdaptateur(permission -> Optional.of(Set.of())));

        // Act
        List<Boolean> ouvertes = portees.stream().map(portee -> portee.estOuverte(PermissionTarification.LIRE)).toList();

        // Assert
        assertThat(ouvertes).containsExactly(true, false, false);
    }

    @Test
    void doitInterrogerLaPorteeDeLaPermissionDemandee() {
        // Arrange
        PorteeTarificationAdaptateur portee = new PorteeTarificationAdaptateur(permission -> "tarification.charger".equals(permission)
                ? Optional.empty() : Optional.of(Set.of()));

        // Act
        List<Boolean> ouvertes = List.of(PermissionTarification.values()).stream().map(portee::estOuverte).toList();

        // Assert
        assertThat(ouvertes).containsExactly(false, true, false);
    }

    @Test
    void doitNeProposerQueLesPartenairesDeNatureFournisseur() {
        // Arrange
        PartenaireVue fournisseur = new PartenaireVue(UUID.randomUUID(), "DIST-NORD", "Distribution Nord", "FOURNISSEUR", Optional.empty());
        PartenaireVue prestataire = new PartenaireVue(UUID.randomUUID(), "PREST", "Prestataire", "PRESTATAIRE", Optional.empty());
        ReferencesTarificationAdaptateur references = new ReferencesTarificationAdaptateur(partenaires(fournisseur, prestataire),
                (Sites) locataire -> List.of());

        // Act
        List<ReferenceVue> fournisseurs = references.fournisseurs(LOCATAIRE);

        // Assert
        assertThat(fournisseurs).containsExactly(new ReferenceVue(fournisseur.id(), "DIST-NORD", "Distribution Nord"));
    }

    @Test
    void doitProposerLesSitesDuTenant() {
        // Arrange
        InstallationVue camp = new InstallationVue(UUID.randomUUID(), "CAMP", "Camp du lac", new InstallationVue.Periode(
                LocalDate.of(2026, 1, 1), Optional.empty()), true, Optional.empty(),
                new InstallationVue.Implantation(Optional.empty(), "America/Toronto", OptionalInt.empty()), 0);
        ReferencesTarificationAdaptateur references = new ReferencesTarificationAdaptateur(partenaires(),
                (Sites) locataire -> locataire.equals(LOCATAIRE) ? List.of(camp) : List.of());

        // Act
        List<ReferenceVue> sites = references.sites(LOCATAIRE);

        // Assert
        assertThat(sites).containsExactly(new ReferenceVue(camp.id(), "CAMP", "Camp du lac"));
    }

    @Test
    void doitRetenirLesArticlesActifsDuFournisseurParCodeProduit() {
        // Arrange
        FournisseurId fournisseur = TarificationFabrique.fournisseur();
        ArticleRepertorieVue article = new ArticleRepertorieVue(UUID.randomUUID(), UUID.randomUUID(), "DN-1", "Caisse de 4 kg", "Poulet");
        List<Object> demande = new ArrayList<>();
        ArticlesTarificationAdaptateur articles = new ArticlesTarificationAdaptateur((locataire, fournisseurId, codes) -> {
            demande.addAll(List.of(locataire, fournisseurId, codes));
            return List.of(article);
        });

        // Act
        Map<String, ArticleRetenu> retenus = articles.actifsParCode(LOCATAIRE, fournisseur, Set.of("DN-1", "DN-9"));

        // Assert
        assertThat(retenus).containsExactly(Map.entry("DN-1", new ArticleRetenu(new ArticleId(article.id()),
                new DenreeId(article.denreeId()), "DN-1", "Poulet", "Caisse de 4 kg")));
        assertThat(demande).containsExactly(LOCATAIRE, fournisseur.valeur().toString(), Set.of("DN-1", "DN-9"));
    }

    @Test
    void doitGarderLePremierArticleDUnCodeRepete() {
        // Arrange
        ArticleRepertorieVue premier = new ArticleRepertorieVue(UUID.randomUUID(), UUID.randomUUID(), "DN-1", "Caisse", "Poulet");
        ArticleRepertorieVue second = new ArticleRepertorieVue(UUID.randomUUID(), UUID.randomUUID(), "DN-1", "Sac", "Poulet");
        ArticlesTarificationAdaptateur articles = new ArticlesTarificationAdaptateur((locataire, fournisseurId, codes) ->
                List.of(premier, second));

        // Act
        Map<String, ArticleRetenu> retenus = articles.actifsParCode(LOCATAIRE, TarificationFabrique.fournisseur(), Set.of("DN-1"));

        // Assert
        assertThat(retenus).extractingByKey("DN-1").extracting(retenu -> retenu.article().valeur()).isEqualTo(premier.id());
    }

    @Test
    void doitLireLeFichierDeListeDePrixSurSesDeuxColonnes() {
        // Arrange
        List<List<String>> colonnesDemandees = new ArrayList<>();
        FichiersListePrixAdaptateur fichiers = new FichiersListePrixAdaptateur((contenu, colonnes) -> {
            colonnesDemandees.add(colonnes);
            return List.of(new LigneFichierVue(2, List.of("DN-1", "4,5"), Optional.empty(), Optional.empty()),
                    new LigneFichierVue(3, List.of("DN-2", "=1"), Optional.of("integration.ligne.formule"), Optional.of("prix")),
                    new LigneFichierVue(4, List.of(), Optional.of("integration.ligne.colonnes"), Optional.empty()));
        });

        // Act
        List<LigneSaisie> lignes = fichiers.lire(new byte[] {1});

        // Assert
        assertThat(lignes).containsExactly(new LigneSaisie(2, "DN-1", "4,5", Optional.empty()),
                new LigneSaisie(3, "DN-2", "=1", Optional.of(new ErreurLigne(Optional.of("prix"), "integration.ligne.formule"))),
                new LigneSaisie(4, "", "", Optional.of(new ErreurLigne(Optional.empty(), "integration.ligne.colonnes"))));
        assertThat(colonnesDemandees).containsExactly(List.of("code_produit", "prix"));
    }

    @Test
    void doitCompleterParDuVideUneLigneAUneSeuleValeur() {
        // Arrange
        FichiersListePrixAdaptateur fichiers = new FichiersListePrixAdaptateur((contenu, colonnes) ->
                List.of(new LigneFichierVue(2, List.of("DN-1"), Optional.of("integration.ligne.colonnes"), Optional.empty())));

        // Act
        List<LigneSaisie> lignes = fichiers.lire(new byte[] {1});

        // Assert
        assertThat(lignes).extracting(LigneSaisie::codeProduit, LigneSaisie::prix).containsExactly(tuple("DN-1", ""));
    }

    private static PartenaireLecture partenaires(PartenaireVue... partenaires) {
        return new PartenaireLecture() {
            @Override
            public List<PartenaireVue> partenaires(LocataireId locataire) {
                return locataire.equals(LOCATAIRE) ? List.of(partenaires) : List.of();
            }

            @Override
            public Optional<PartenaireVue> partenaire(LocataireId locataire, PartenaireId partenaire) {
                return Optional.empty();
            }

            @Override
            public List<AffectationVue> affectations(LocataireId locataire, PartenaireId partenaire, LocalDate aujourdhui) {
                return List.of();
            }

            @Override
            public Set<UUID> sitesDesservis(LocataireId locataire, PartenaireId partenaire, LocalDate aujourdhui) {
                return Set.of();
            }
        };
    }

    /** Doublure du répertoire des sites : une fonction du tenant. */
    private interface Sites extends RepertoireInstallations {
        @Override
        default Optional<InstallationVue> installation(LocataireId locataire, String installationId) {
            return Optional.empty();
        }
    }
}
