package ca.vinaitsolution.vinafoodservice.locataire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.FournisseursIdentite;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.LocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.OrganisationLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.LocataireVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.OrganisationListeeVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.FournisseurIdentite;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Locataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ModulesLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.EmetteurDejaUtilise;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.DestructionRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.FournisseurIdentiteRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.LocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ModulesLocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ReleveLicencesRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.MotifSuspension;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.DestructionFabrique;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.FournisseurFabrique;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.LocataireFabrique;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.RelevesLicencesContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Simultaneite;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Registre des tenants sur PostgreSQL (VF-69) : ce que montrent la console, la page de connexion et le contrôle du tenant actif ; ce
 * qu'une écriture laisse intact ; ce que deux écritures simultanées ne peuvent pas obtenir.
 */
class RegistrePlateformePostgresTest extends IntegrationPostgres {

    private final String emetteur = "https://idp.exemple.ca/" + UUID.randomUUID();

    @Autowired
    private LocataireRepository locataires;
    @Autowired
    private LocataireLecture console;
    @Autowired
    private RegistreLocataires controle;
    @Autowired
    private ModulesLocataireRepository modules;
    @Autowired
    private FournisseurIdentiteRepository fournisseurs;
    @Autowired
    private FournisseursIdentite emetteurs;
    @Autowired
    private OrganisationLecture organisations;
    @Autowired
    private DestructionRepository destructions;
    @Autowired
    private ReleveLicencesRepository releves;
    @Autowired
    private TransactionTemplate transaction;

    private Locataire locataire;

    @BeforeEach
    void inscrireLeTenant() {
        locataire = inscrit();
    }

    @Test
    void doitDireActifLeSeulTenantInscritEtNonSuspendu() {
        // Arrange
        Locataire suspendu = suspendu();

        // Act
        boolean estActif = controle.estActif(locataire.id());

        // Assert
        assertThat(estActif).isTrue();
        assertThat(controle.estActif(suspendu.id())).isFalse();
        assertThat(controle.estActif(new LocataireId(UUID.randomUUID()))).isFalse();
    }

    @Test
    void doitNeReconnaitreLAdministrateurInitialQueDansSonTenant() {
        // Arrange
        String sujet = locataire.administrateurInitial().valeur();

        // Act
        boolean estReconnu = controle.estAdministrateurInitial(locataire.id(), sujet);

        // Assert
        assertThat(estReconnu).isTrue();
        assertThat(controle.estAdministrateurInitial(locataire.id(), sujet + "-autre")).isFalse();
        assertThat(controle.estAdministrateurInitial(new LocataireId(UUID.randomUUID()), sujet)).isFalse();
    }

    @Test
    void doitListerLeRegistreParCodeAvecSonTotal() {
        // Arrange
        long inscrits = proprietaire().sql("SELECT count(*) FROM locataire.locataire").query(Long.class).single();
        List<String> attendus = proprietaire().sql("SELECT code FROM locataire.locataire ORDER BY code LIMIT 3 OFFSET 3")
                .query(String.class).list();

        // Act
        Page<LocataireVue> page = console.lister(new Pagination(2, 3));

        // Assert
        assertThat(page.elements()).extracting(LocataireVue::code).containsExactlyElementsOf(attendus);
        assertThat(page).extracting(Page::page, Page::taille, Page::total).containsExactly(2, 3, inscrits);
    }

    @Test
    void doitRendreUnePageVideEtLeTotalAuDelaDuDernierTenant() {
        // Arrange
        long inscrits = proprietaire().sql("SELECT count(*) FROM locataire.locataire").query(Long.class).single();

        // Act
        Page<LocataireVue> page = console.lister(new Pagination(Pagination.PAGE_MAXIMALE, Pagination.TAILLE_MAXIMALE));

        // Assert
        assertThat(page).isEqualTo(new Page<>(List.of(), Pagination.PAGE_MAXIMALE, Pagination.TAILLE_MAXIMALE, inscrits));
    }

    @Test
    void doitLaisserIntactLeResteDuRegistreALaSuspension() {
        // Arrange
        ModulesLocataire inactifs = new ModulesLocataire(locataire.id(), Set.of(new CodeModule("menu")));
        FournisseurIdentite fournisseur = FournisseurFabrique.actif(locataire.id(), emetteur);
        modules.enregistrer(inactifs);
        fournisseurs.enregistrer(fournisseur);
        destructions.ajouter(DestructionFabrique.demandee(locataire.id()));
        Instant avant = modifieLe();

        // Act
        suspendre(locataire);

        // Assert
        assertThat(modules.charger(locataire.id())).contains(inactifs);
        assertThat(fournisseurs.charger(locataire.id())).contains(fournisseur);
        assertThat(destructions.charger(locataire.id())).isPresent();
        assertThat(modifieLe()).isAfter(avant);
    }

    @Test
    void doitTaireALaConnexionUneOrganisationSuspendueMaisReconnaitreSonEmetteur() {
        // Arrange
        fournisseurs.enregistrer(FournisseurFabrique.visible(locataire.id(), emetteur));
        CodeLocataire code = locataire.profil().code();
        boolean etaitProposee = organisations.parCode(code).isPresent() && codesVisibles().contains(code.valeur());

        // Act
        suspendre(locataire);

        // Assert
        assertThat(etaitProposee).isTrue();
        assertThat(organisations.parCode(code)).isEmpty();
        assertThat(codesVisibles()).doesNotContain(code.valeur());
        assertThat(emetteurs.actifParEmetteur(emetteur)).get().satisfies(vue -> assertThat(vue.locataire()).isEqualTo(locataire.id()));
    }

    @Test
    void doitTaireUneOrganisationVisibleDontLeFournisseurEstInactif() {
        // Arrange
        FournisseurIdentite visible = FournisseurFabrique.visible(locataire.id(), emetteur);
        FournisseurIdentite inactif = new FournisseurIdentite(locataire.id(), visible.adresses(), visible.client(),
                new FournisseurIdentite.Reglage(visible.reglage().revendication(), false, true));

        // Act
        fournisseurs.enregistrer(inactif);

        // Assert
        assertThat(codesVisibles()).doesNotContain(locataire.profil().code().valeur());
        assertThat(organisations.parCode(locataire.profil().code())).isEmpty();
        assertThat(emetteurs.actifParEmetteur(emetteur)).isEmpty();
    }

    /** Documents antérieurs à MT-12 b : la visibilité n'y figure pas et vaut faux. */
    @Test
    void doitTaireDansLaListeUnDocumentAncienSansVisibilite() {
        // Arrange
        fournisseurs.enregistrer(FournisseurFabrique.visible(locataire.id(), emetteur));

        // Act
        proprietaire().sql("UPDATE locataire.locataire SET fournisseur_identite = fournisseur_identite - 'estVisibleAuChoix' "
                + "WHERE locataire_id = :id").param("id", locataire.id().valeur()).update();

        // Assert
        assertThat(codesVisibles()).doesNotContain(locataire.profil().code().valeur());
    }

    @Test
    void doitAttribuerUnEmetteurAUnSeulTenantMalgreDeuxEnregistrementsSimultanes() {
        // Arrange
        LocataireId autre = inscrit().id();

        // Act
        Simultaneite.Issues<Boolean> issues = Simultaneite.jouer(transaction, () -> enregistre(locataire.id()), () -> enregistre(autre));

        // Assert
        assertThat(issues).isEqualTo(new Simultaneite.Issues<>(true, false));
        assertThat(emetteurs.actifParEmetteur(emetteur)).get().satisfies(vue -> assertThat(vue.locataire()).isEqualTo(locataire.id()));
    }

    @Test
    void doitGarderUnSeulReleveParJourMalgreDeuxAjoutsSimultanes() {
        // Act
        Simultaneite.Issues<Boolean> issues = Simultaneite.jouer(transaction,
                () -> releves.ajouter(RelevesLicencesContrat.releve(locataire.id(), 0, 12)),
                () -> releves.ajouter(RelevesLicencesContrat.releve(locataire.id(), 0, 99)));

        // Assert
        assertThat(issues).isEqualTo(new Simultaneite.Issues<>(true, false));
    }

    private boolean enregistre(LocataireId tenant) {
        try {
            fournisseurs.enregistrer(FournisseurFabrique.actif(tenant, emetteur));
            return true;
        } catch (EmetteurDejaUtilise refus) {
            return false;
        }
    }

    private List<String> codesVisibles() {
        return organisations.visibles().stream().map(OrganisationListeeVue::code).toList();
    }

    private Instant modifieLe() {
        return proprietaire().sql("SELECT modifie_le FROM locataire.locataire WHERE locataire_id = :id")
                .param("id", locataire.id().valeur()).query(java.sql.Timestamp.class).single().toInstant();
    }

    private Locataire suspendu() {
        Locataire suspendu = inscrit();
        suspendre(suspendu);
        return suspendu;
    }

    private void suspendre(Locataire tenant) {
        tenant.suspendre(new MotifSuspension("Contrat résilié"));
        locataires.mettreAJour(tenant);
    }

    private Locataire inscrit() {
        Locataire nouveau = LocataireFabrique.locataire(LocataireFabrique.codeUnique());
        locataires.ajouter(nouveau);
        return nouveau;
    }
}
