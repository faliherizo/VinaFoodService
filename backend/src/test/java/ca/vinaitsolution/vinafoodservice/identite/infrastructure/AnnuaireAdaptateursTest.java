package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AnnuaireLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.CorrespondanceGroupeVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EntreeJournalAccesVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.PlageReseauVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CorrespondanceGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.PlageReseauInterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CorrespondanceGroupeRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.DefiSecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.PlageReseauRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.SecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CorrespondanceGroupeId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseauId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AnnuaireRepositoriesContrat;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** VM-06 sur PostgreSQL réel (RLS, rôle applicatif) : contrat des ports de données, journal des accès en ajout seul, lectures paginées. */
class AnnuaireAdaptateursTest extends IntegrationPostgres implements AnnuaireRepositoriesContrat {

    @Autowired
    private ParametresAnnuaireRepository parametres;
    @Autowired
    private CorrespondanceGroupeRepository correspondances;
    @Autowired
    private PlageReseauRepository plages;
    @Autowired
    private AttributionAnnuaireRepository attributions;
    @Autowired
    private CompteAnnuaireRepository comptes;
    @Autowired
    private SecondFacteurRepository facteurs;
    @Autowired
    private DefiSecondFacteurRepository defis;
    @Autowired
    private UtilisateurRepository utilisateurs;
    @Autowired
    private RoleRepository roles;
    @Autowired
    private JournalAcces journal;
    @Autowired
    private AnnuaireLecture lecture;

    @Override
    public ParametresAnnuaireRepository parametres() {
        return parametres;
    }

    @Override
    public CorrespondanceGroupeRepository correspondances() {
        return correspondances;
    }

    @Override
    public PlageReseauRepository plages() {
        return plages;
    }

    @Override
    public AttributionAnnuaireRepository attributions() {
        return attributions;
    }

    @Override
    public CompteAnnuaireRepository comptes() {
        return comptes;
    }

    @Override
    public SecondFacteurRepository facteurs() {
        return facteurs;
    }

    @Override
    public DefiSecondFacteurRepository defis() {
        return defis;
    }

    @Override
    public UtilisateurRepository utilisateurs() {
        return utilisateurs;
    }

    @Override
    public RoleRepository roles() {
        return roles;
    }

    @Test
    void doitJournaliserLesAccesEtLesRelireDuPlusRecentAuPlusAncien() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        journal.consigner(new EvenementAcces(locataire, EvenementAcces.Nature.CONNEXION_REFUSEE, Optional.empty(),
                Optional.of(MethodeAuthentification.ANNUAIRE), AdresseReseau.lire("203.0.113.9"), ""));

        // Act
        journal.consigner(new EvenementAcces(locataire, EvenementAcces.Nature.CONNEXION_REUSSIE, Optional.of(new SujetUtilisateur("jtremblay")),
                Optional.empty(), Optional.empty(), "détail"));

        // Assert
        Page<EntreeJournalAccesVue> page = lecture.journal(locataire, new Pagination(1, 10));
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(EntreeJournalAccesVue::nature).containsExactlyInAnyOrder("CONNEXION_REFUSEE",
                "CONNEXION_REUSSIE");
        assertThat(page.elements()).anySatisfy(entree -> {
            assertThat(entree.origine()).isEqualTo("203.0.113.9");
            assertThat(entree.methode()).isEqualTo("annuaire");
            assertThat(entree.sujet()).isEmpty();
            assertThat(entree.detail()).isEmpty();
        });
        assertThat(page.elements()).anySatisfy(entree -> assertThat(entree.detail()).isEqualTo("détail"));
        assertThat(lecture.journal(new LocataireId(UUID.randomUUID()), new Pagination(1, 10)).total()).isZero();
    }

    @Test
    void doitInterdireAuRoleApplicatifDeModifierLeJournalDesAcces() {
        // Arrange
        var base = org.springframework.jdbc.core.simple.JdbcClient.create(new org.springframework.jdbc.datasource.DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), ROLE_APPLICATION, ROLE_APPLICATION));

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> base.sql("DELETE FROM identite.journal_acces").update());
    }

    @Test
    void doitPaginerLesCorrespondancesEtLesPlagesDuTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Role role = IdentiteFabrique.role(locataire, "r" + UUID.randomUUID().toString().substring(0, 8), "inventaire.lire");
        roles.ajouter(role);
        correspondances.ajouter(new CorrespondanceGroupe(new CorrespondanceGroupeId(UUID.randomUUID()), locataire,
                new NomDistinctif("cn=b,dc=x"), role.id()));
        correspondances.ajouter(new CorrespondanceGroupe(new CorrespondanceGroupeId(UUID.randomUUID()), locataire,
                new NomDistinctif("cn=a,dc=x"), role.id()));
        plages.ajouter(new PlageReseauInterne(new PlageReseauId(UUID.randomUUID()), locataire, PlageReseau.lire("10.1.0.0/16"), "Un"));

        // Act
        Page<CorrespondanceGroupeVue> page = lecture.correspondances(locataire, new Pagination(1, 1));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(CorrespondanceGroupeVue::groupe).containsExactly("cn=a,dc=x");
        assertThat(page.elements().getFirst().roleId()).isEqualTo(role.id().valeur());
        Page<PlageReseauVue> plagesLues = lecture.plages(locataire, new Pagination(1, 10));
        assertThat(plagesLues.elements()).extracting(PlageReseauVue::plage, PlageReseauVue::libelle)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("10.1.0.0/16", "Un"));
        assertThat(plagesLues.elements().getFirst().id()).isNotNull();
    }

    @Test
    void doitEcarterUnePlageAlteréeEnBase() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        proprietaire().sql("INSERT INTO identite.plage_reseau_interne (locataire_id, id, plage, libelle) VALUES (:t, :i, '0.0.0.0/0', 'x')")
                .param("t", locataire.valeur()).param("i", UUID.randomUUID()).update();

        // Act
        var lues = plages.plages(locataire);

        // Assert
        assertThat(lues).isEmpty();
    }
}
