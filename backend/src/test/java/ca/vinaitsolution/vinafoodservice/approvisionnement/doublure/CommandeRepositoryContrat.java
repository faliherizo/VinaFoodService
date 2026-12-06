package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.critere.CriteresCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteCommandee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat des ports des commandes, exécuté contre la doublure et contre PostgreSQL (LSP) : relue telle qu'ajoutée dans son tenant
 * seulement, écrite sur la version lue avec ses quantités, refus concurrent ; liste filtrée par site, fournisseur, état, sites de la
 * portée ou fournisseur rattaché (bons envoyés seulement), plus récente d'abord, avec montant et nombre de lignes.
 */
public interface CommandeRepositoryContrat {

    Instant PLUS_TARD = Instant.parse("2026-12-05T15:00:00Z");
    Pagination PREMIERE_PAGE = new Pagination(1, 20);

    CommandeRepository commandes();

    CommandeLecture lecture();

    CommandeFabrique fabrique();

    @Test
    default void doitRelireLaCommandeTelleQuAjoutee() {
        // Arrange
        CommandeFournisseur commande = fabrique().commande(new LocataireId(UUID.randomUUID()));

        // Act
        commandes().ajouter(commande);

        // Assert
        assertThat(commandes().charger(commande.locataire(), commande.id())).get().usingRecursiveComparison()
                .withComparatorForType(BigDecimal::compareTo, BigDecimal.class).isEqualTo(commande);
    }

    @Test
    default void doitTaireLaCommandeDUnAutreTenant() {
        // Arrange
        CommandeFournisseur commande = fabrique().commande(new LocataireId(UUID.randomUUID()));
        commandes().ajouter(commande);

        // Act
        Optional<CommandeFournisseur> relue = commandes().charger(new LocataireId(UUID.randomUUID()), commande.id());

        // Assert
        assertThat(relue).isEmpty();
        assertThat(lecture().commande(new LocataireId(UUID.randomUUID()), commande.id())).isEmpty();
    }

    @Test
    default void doitEnregistrerLesQuantitesEtLaDecisionSurLaVersionLue() {
        // Arrange
        CommandeFournisseur commande = fabrique().commande(new LocataireId(UUID.randomUUID()));
        commandes().ajouter(commande);
        commande.commander(CommandeFabrique.POULET, new QuantiteCommandee(new BigDecimal("2.5")), modification(0, CommandeFabrique.CHEF));
        commande.soumettre(modification(1, CommandeFabrique.CHEF));
        commande.retourner(new Commentaire("Réduisez le lait."), modification(2, CommandeFabrique.CONSEILLER));

        // Act
        commandes().enregistrer(commande, VersionAgregat.INITIALE);

        // Assert
        assertThat(commandes().charger(commande.locataire(), commande.id())).get().usingRecursiveComparison()
                .withComparatorForType(BigDecimal::compareTo, BigDecimal.class).isEqualTo(commande);
    }

    @Test
    default void doitRefuserUnEnregistrementSurUneVersionPerimee() {
        // Arrange
        CommandeFournisseur commande = fabrique().commande(new LocataireId(UUID.randomUUID()));
        commandes().ajouter(commande);
        commande.soumettre(modification(0, CommandeFabrique.CHEF));
        commandes().enregistrer(commande, VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> commandes().enregistrer(commande, VersionAgregat.INITIALE));
    }

    @Test
    default void doitLireLeDetailAvecSesLignesOrdonneesParDenree() {
        // Arrange
        CommandeFournisseur commande = fabrique().commande(new LocataireId(UUID.randomUUID()));
        commandes().ajouter(commande);
        commande.soumettre(modification(0, CommandeFabrique.CHEF));
        commandes().enregistrer(commande, VersionAgregat.INITIALE);
        commande.valider(modification(1, CommandeFabrique.CONSEILLER));
        commandes().enregistrer(commande, new VersionAgregat(1));

        // Act
        CommandeDetailVue detail = lecture().commande(commande.locataire(), commande.id()).orElseThrow();

        // Assert
        assertThat(detail.etat()).isEqualTo("ENVOYEE");
        assertThat(detail.suivi().version()).isEqualTo(2);
        assertThat(detail.suivi().soumission()).map(CommandeDetailVue.Acte::par).contains(CommandeFabrique.CHEF.sujet());
        assertThat(detail.suivi().decision().acte()).map(CommandeDetailVue.Acte::par).contains(CommandeFabrique.CONSEILLER.sujet());
        assertThat(detail.suivi().decision().envoyeeLe()).contains(PLUS_TARD);
        assertThat(detail.lignes()).extracting(ligne -> ligne.denree().nom()).containsExactly("Lait 2 %", "Poitrine de poulet");
        assertThat(detail.lignes().get(1).besoin().net()).isEqualByComparingTo("8");
        assertThat(detail.commande().bilan().montant()).isEqualByComparingTo("110.90");
        assertThat(detail.periode().du()).isEqualTo(CommandeFabrique.LUNDI);
    }

    @Test
    default void doitListerLaPlusRecenteDAbordAvecSonBilan() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        SiteId site = new SiteId(UUID.randomUUID());
        FournisseurId fournisseur = new FournisseurId(UUID.randomUUID());
        CommandeFournisseur ancienne = fabrique().commande(locataire, site, fournisseur, CommandeFabrique.PREPAREE);
        CommandeFournisseur recente = fabrique().commande(locataire, site, fournisseur, PLUS_TARD);
        commandes().ajouter(ancienne);
        commandes().ajouter(recente);

        // Act
        Page<CommandeVue> page = lecture().commandes(locataire, criteres(Optional.empty(), Optional.empty()), PREMIERE_PAGE);

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(CommandeVue::id).containsExactly(recente.id().valeur(), ancienne.id().valeur());
        assertThat(page.elements().get(0).bilan().lignes()).isEqualTo(2);
        assertThat(page.elements().get(0).bilan().montant()).isEqualByComparingTo("110.90");
    }

    @Test
    default void doitFiltrerParSiteFournisseurEtEtat() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CommandeFournisseur retenue = fabrique().commande(locataire);
        commandes().ajouter(retenue);
        commandes().ajouter(fabrique().commande(locataire, retenue.entete().site(), new FournisseurId(UUID.randomUUID()), PLUS_TARD));
        commandes().ajouter(fabrique().commande(locataire, new SiteId(UUID.randomUUID()), retenue.entete().fournisseur(), PLUS_TARD));
        CriteresCommandes.Filtres filtres = new CriteresCommandes.Filtres(Optional.of(retenue.entete().site()),
                Optional.of(retenue.entete().fournisseur()), Optional.of(EtatCommandeFournisseur.BROUILLON));

        // Act
        Page<CommandeVue> page = lecture().commandes(locataire, new CriteresCommandes(filtres, Optional.empty(), Optional.empty()),
                PREMIERE_PAGE);

        // Assert
        assertThat(page.elements()).extracting(CommandeVue::id).containsExactly(retenue.id().valeur());
    }

    @Test
    default void doitExclureLesEtatsNonDemandes() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        commandes().ajouter(fabrique().commande(locataire));
        CriteresCommandes.Filtres envoyees = new CriteresCommandes.Filtres(Optional.empty(), Optional.empty(),
                Optional.of(EtatCommandeFournisseur.ENVOYEE));

        // Act
        Page<CommandeVue> page = lecture().commandes(locataire, new CriteresCommandes(envoyees, Optional.empty(), Optional.empty()),
                PREMIERE_PAGE);

        // Assert
        assertThat(page.elements()).isEmpty();
    }

    @Test
    default void doitLimiterAuxSitesDeLaPortee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CommandeFournisseur visible = fabrique().commande(locataire);
        commandes().ajouter(visible);
        commandes().ajouter(fabrique().commande(locataire));

        // Act
        Page<CommandeVue> page = lecture().commandes(locataire, criteres(Optional.of(Set.of(visible.entete().site())), Optional.empty()),
                PREMIERE_PAGE);

        // Assert
        assertThat(page.elements()).extracting(CommandeVue::id).containsExactly(visible.id().valeur());
    }

    @Test
    default void doitNeRienListerAUnePorteeSansSite() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        commandes().ajouter(fabrique().commande(locataire));

        // Act
        Page<CommandeVue> page = lecture().commandes(locataire, criteres(Optional.of(Set.of()), Optional.empty()), PREMIERE_PAGE);

        // Assert
        assertThat(page.total()).isZero();
    }

    @Test
    default void doitLimiterLeFournisseurRattacheASesBonsEnvoyes() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CommandeFournisseur envoyee = fabrique().commande(locataire);
        commandes().ajouter(envoyee);
        envoyee.soumettre(modification(0, CommandeFabrique.CHEF));
        commandes().enregistrer(envoyee, VersionAgregat.INITIALE);
        envoyee.valider(modification(1, CommandeFabrique.CONSEILLER));
        commandes().enregistrer(envoyee, new VersionAgregat(1));
        commandes().ajouter(fabrique().commande(locataire, envoyee.entete().site(), envoyee.entete().fournisseur(), PLUS_TARD));

        // Act
        Page<CommandeVue> page = lecture().commandes(locataire, criteres(Optional.of(Set.of()), Optional.of(envoyee.entete().fournisseur())),
                PREMIERE_PAGE);

        // Assert
        assertThat(page.elements()).extracting(CommandeVue::id).containsExactly(envoyee.id().valeur());
    }

    @Test
    default void doitPaginerLaListe() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        commandes().ajouter(fabrique().commande(locataire));
        commandes().ajouter(fabrique().commande(locataire));

        // Act
        Page<CommandeVue> page = lecture().commandes(locataire, criteres(Optional.empty(), Optional.empty()), new Pagination(2, 1));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).hasSize(1);
    }

    @Test
    default void doitTaireUneCommandeInconnue() {
        // Act
        Optional<CommandeDetailVue> detail = lecture().commande(new LocataireId(UUID.randomUUID()), new CommandeId(UUID.randomUUID()));

        // Assert
        assertThat(detail).isEmpty();
    }

    private static CriteresCommandes criteres(Optional<Set<SiteId>> sites, Optional<FournisseurId> rattache) {
        return new CriteresCommandes(CriteresCommandes.Filtres.AUCUN, sites, rattache);
    }

    private static Modification modification(long versionLue, Acteur auteur) {
        return new Modification(new VersionAgregat(versionLue), auteur, PLUS_TARD);
    }
}
