package ca.vinaitsolution.vinafoodservice.production.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.production.application.commande.EnregistrerPerteCommande;
import ca.vinaitsolution.vinafoodservice.production.application.commande.RemplacerParametresProductionCommande;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.RemplacerParametresProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.critere.CriteresPertes;
import ca.vinaitsolution.vinafoodservice.production.application.port.CoutsProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.ReferencesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.requete.JourneeProductionRequete;
import ca.vinaitsolution.vinafoodservice.production.application.requete.LireParametresProductionRequete;
import ca.vinaitsolution.vinafoodservice.production.application.requete.ListerMetsRequete;
import ca.vinaitsolution.vinafoodservice.production.application.requete.ListerPertesRequete;
import ca.vinaitsolution.vinafoodservice.production.application.requete.ListerSurplusRequete;
import ca.vinaitsolution.vinafoodservice.production.application.requete.RechercherDenreesRequete;
import ca.vinaitsolution.vinafoodservice.production.application.requete.ReferencesProductionRequete;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.JourneeProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.LireParametresProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.ListerMetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.ListerPertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.ListerSurplusGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.RechercherDenreesGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.ReferencesProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.vue.DenreeProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.JourneeProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.MetsProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ParametresProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PerteVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ReferencesProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PermissionProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.doublure.BancProduction;
import ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.JOUR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Lectures du module production (VF-13) : référentiels, mets, denrées, journée, registres et paramètres ; portée de lecture. */
class RequetesProductionTest {

    private final BancProduction banc = new BancProduction();
    private final Pagination premiere = new Pagination(1, 20);

    @Test
    void doitRendreLesReferentielsDuSiteEtNommerLesCataloguesManquants() {
        // Arrange
        ReferencesProductionGestionnaire references = new ReferencesProductionGestionnaire(banc.sources, banc.sources, banc.siteLisible);

        // Act
        ReferencesProductionVue vue = references.traiter(new ReferencesProductionRequete(banc.locataire, banc.camp));

        // Assert
        assertThat(vue.typesRepas()).extracting(reference -> reference.id()).containsExactly(banc.diner);
        assertThat(vue.categoriesPerte()).hasSize(1);
        assertThat(vue.causesPerte()).hasSize(1);
        assertThat(vue.unites()).isEmpty();
        assertThat(vue.lieux()).extracting(lieu -> lieu.id()).containsExactly(banc.chambreFroide);
        assertThat(vue.cataloguesManquants()).isEmpty();
    }

    @Test
    void doitNommerUnCatalogueNonDesigne() {
        // Arrange
        BancProduction vierge = new BancProduction();
        ReferencesProductionGestionnaire references = new ReferencesProductionGestionnaire(
                (locataire, role) -> ReferencesProduction.ROLE_REPAS.equals(role) ? Optional.empty()
                        : vierge.sources.valeurs(locataire, role), vierge.sources, vierge.siteLisible);

        // Act
        ReferencesProductionVue vue = references.traiter(new ReferencesProductionRequete(vierge.locataire, vierge.camp));

        // Assert
        assertThat(vue.cataloguesManquants()).containsExactly(ReferencesProduction.ROLE_REPAS);
        assertThat(vue.typesRepas()).isEmpty();
    }

    @Test
    void doitRendreIntrouvableUnSiteHorsDeLaPorteeDeLecture() {
        // Arrange
        banc.restrictions.put(PermissionProduction.LIRE.code(), Set.of(UUID.randomUUID()));
        ListerSurplusGestionnaire surplus = new ListerSurplusGestionnaire(banc.registres, banc.siteLisible);
        ListerSurplusRequete requete = new ListerSurplusRequete(banc.locataire, banc.camp, JOUR, premiere);

        // Act & Assert
        assertThatExceptionOfType(SiteIntrouvable.class).isThrownBy(() -> surplus.traiter(requete));
    }

    @Test
    void doitRendreIntrouvableUnSiteInconnu() {
        // Arrange
        ListerSurplusGestionnaire surplus = new ListerSurplusGestionnaire(banc.registres, banc.siteLisible);
        ListerSurplusRequete requete = new ListerSurplusRequete(banc.locataire, ProductionFabrique.site(), JOUR, premiere);

        // Act & Assert
        assertThatExceptionOfType(SiteIntrouvable.class).isThrownBy(() -> surplus.traiter(requete));
    }

    @Test
    void doitGarderLisiblesLesRegistresDUnSiteFerme() {
        // Arrange
        SiteId ferme = banc.sources.fermer();
        ListerSurplusGestionnaire surplus = new ListerSurplusGestionnaire(banc.registres, banc.siteLisible);

        // Act
        Page<SurplusVue> lus = surplus.traiter(new ListerSurplusRequete(banc.locataire, ferme, JOUR, premiere));

        // Assert
        assertThat(lus.total()).isZero();
    }

    @Test
    void doitListerLesMetsActifsParNom() {
        // Act
        Page<MetsProductionVue> mets = new ListerMetsGestionnaire(banc.sources).traiter(new ListerMetsRequete(banc.locataire, premiere));

        // Assert
        assertThat(mets.elements()).extracting(MetsProductionVue::nom).containsExactly("Pouding aux biscuits", "Poulet à la crème");
    }

    @Test
    void doitChercherLesDenreesActivesSurUnTexteNettoye() {
        // Arrange
        banc.sources.inscrireDenree("Tofu ferme", true);
        banc.sources.inscrireDenree("Tofu soyeux", false);

        // Act
        List<DenreeProductionVue> trouvees = new RechercherDenreesGestionnaire(banc.sources)
                .traiter(new RechercherDenreesRequete(banc.locataire, "  Tofu "));

        // Assert
        assertThat(trouvees).extracting(DenreeProductionVue::nom).containsExactly("Tofu ferme");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" T ", "LONG"})
    void doitRefuserUnTexteDeRechercheHorsBornes(String saisie) {
        // Arrange
        String texte = "LONG".equals(saisie) ? "t".repeat(101) : saisie;
        RechercherDenreesGestionnaire recherche = new RechercherDenreesGestionnaire(banc.sources);
        RechercherDenreesRequete requete = new RechercherDenreesRequete(banc.locataire, texte);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> recherche.traiter(requete))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("texte", "production.denree.texte-invalide"));
    }

    @Test
    void doitRendreLaJourneeAvecLeSeuilParDefaut() {
        // Arrange
        JourneeProductionGestionnaire journee = new JourneeProductionGestionnaire(banc.registres, banc.registres, banc.siteLisible);

        // Act
        JourneeProductionVue vue = journee.traiter(new JourneeProductionRequete(banc.locataire, banc.camp, JOUR));

        // Assert
        assertThat(vue.seuilEcartPourcentage()).isEqualTo(10);
        assertThat(vue.siteId()).isEqualTo(banc.camp.valeur());
        assertThat(vue.productions()).isEmpty();
    }

    @Test
    void doitRendreLaJourneeAvecLeSeuilDuTenant() {
        // Arrange
        remplacerParametres(25, 4);
        JourneeProductionGestionnaire journee = new JourneeProductionGestionnaire(banc.registres, banc.registres, banc.siteLisible);

        // Act
        JourneeProductionVue vue = journee.traiter(new JourneeProductionRequete(banc.locataire, banc.camp, JOUR));

        // Assert
        assertThat(vue.seuilEcartPourcentage()).isEqualTo(25);
    }

    @Test
    void doitRendreLesParametresParDefautALaVersionZero() {
        // Act
        ParametresProductionVue vue = new LireParametresProductionGestionnaire(banc.registres)
                .traiter(new LireParametresProductionRequete(banc.locataire));

        // Assert
        assertThat(vue).isEqualTo(new ParametresProductionVue(10, 2, 0));
    }

    @Test
    void doitRendreLesParametresEnregistres() {
        // Arrange
        remplacerParametres(25, 4);

        // Act
        ParametresProductionVue vue = new LireParametresProductionGestionnaire(banc.registres)
                .traiter(new LireParametresProductionRequete(banc.locataire));

        // Assert
        assertThat(vue).isEqualTo(new ParametresProductionVue(25, 4, 1));
    }

    @Test
    void doitRendreLaValeurDesPertesAQuiLitLesCouts() {
        // Arrange
        inscrirePerteValorisee();

        // Act
        Page<PerteVue> pertes = pertes().traiter(requetePertes(JOUR, JOUR));

        // Assert
        assertThat(pertes.elements()).singleElement().satisfies(perte ->
                assertThat(perte.evaluation().valeur()).contains(new BigDecimal("9.60")));
    }

    @Test
    void doitMasquerLaValeurAQuiNeLitPasLesCoutsDuSite() {
        // Arrange
        inscrirePerteValorisee();
        banc.restrictions.put(CoutsProduction.PERMISSION_LECTURE, Set.of(UUID.randomUUID()));

        // Act
        Page<PerteVue> pertes = pertes().traiter(requetePertes(JOUR, JOUR));

        // Assert
        assertThat(pertes.elements()).singleElement().satisfies(perte -> {
            assertThat(perte.evaluation().valeur()).isEmpty();
            assertThat(perte.evaluation().valeurPartielle()).isFalse();
            assertThat(perte.constat().quantite()).isEqualByComparingTo("3");
        });
    }

    @Test
    void doitMasquerLaValeurAUnUtilisateurQuiNeDetientPasLaPermission() {
        // Arrange
        inscrirePerteValorisee();
        ListerPertesGestionnaire pertes = new ListerPertesGestionnaire(banc.registres, banc.siteLisible,
                permission -> CoutsProduction.PERMISSION_LECTURE.equals(permission) ? Optional.of(Set.of()) : Optional.empty());

        // Act
        Page<PerteVue> lues = pertes.traiter(requetePertes(JOUR, JOUR));

        // Assert
        assertThat(lues.elements()).singleElement().satisfies(perte -> assertThat(perte.evaluation().valeur()).isEmpty());
    }

    @Test
    void doitMasquerLaValeurQuandLaPermissionNEstDetenueNullePart() {
        // Arrange
        inscrirePerteValorisee();
        ListerPertesGestionnaire pertes = new ListerPertesGestionnaire(banc.registres, banc.siteLisible,
                new PorteeUtilisateur() {
                    @Override
                    public Optional<Set<UUID>> installationsAutorisees(String permission) {
                        return Optional.empty();
                    }

                    @Override
                    public boolean detient(String permission) {
                        return false;
                    }
                });

        // Act
        Page<PerteVue> lues = pertes.traiter(requetePertes(JOUR, JOUR));

        // Assert
        assertThat(lues.elements()).singleElement().satisfies(perte -> assertThat(perte.evaluation().valeur()).isEmpty());
    }

    @Test
    void doitRefuserUnePeriodeInverseeOuTropLongue() {
        // Arrange
        ListerPertesGestionnaire pertes = pertes();
        ListerPertesRequete inversee = requetePertes(JOUR, JOUR.minusDays(1));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> pertes.traiter(inversee))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("au", "production.periode-invalide"));
    }

    @Test
    void doitRefuserUnePeriodeDePlusDeTrenteEtUnJours() {
        // Arrange
        ListerPertesGestionnaire pertes = pertes();
        ListerPertesRequete longue = requetePertes(JOUR.minusDays(31), JOUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> pertes.traiter(longue));
    }

    @Test
    void doitAccepterUnePeriodeDeTrenteEtUnJours() {
        // Act
        Page<PerteVue> lues = pertes().traiter(requetePertes(JOUR.minusDays(30), JOUR));

        // Assert
        assertThat(lues.total()).isZero();
    }

    private ListerPertesGestionnaire pertes() {
        return new ListerPertesGestionnaire(banc.registres, banc.siteLisible, banc.portee);
    }

    private ListerPertesRequete requetePertes(LocalDate du, LocalDate au) {
        return new ListerPertesRequete(banc.locataire, new CriteresPertes(banc.camp, du, au), premiere);
    }

    private void inscrirePerteValorisee() {
        banc.sources.couter(banc.pouding, "3.20", false);
        banc.perte().traiter(new EnregistrerPerteCommande(banc.locataire, new EnregistrerPerteCommande.Constat(
                Optional.of(banc.camp.valeur()), Optional.of(JOUR), Optional.of(banc.diner),
                new EnregistrerPerteCommande.Objet("METS", Optional.of(banc.pouding.valeur())), new BigDecimal("3")),
                new EnregistrerPerteCommande.Classement(Optional.of(banc.retours), Optional.of(banc.refus), Optional.empty(), null),
                false, CHEF));
    }

    private void remplacerParametres(int seuil, int duree) {
        new RemplacerParametresProductionGestionnaire(banc.registres, banc.horloge).traiter(new RemplacerParametresProductionCommande(
                banc.locataire, VersionAgregat.INITIALE, new RemplacerParametresProductionCommande.Reglage(seuil, duree), CHEF));
    }
}
