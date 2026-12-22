package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.RoleTenantVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerMesAbonnementsCommande.CibleSaisie;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.EmettreAvisAlertesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.MarquerAvisLuCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerAbonnementsRoleCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerMesAbonnementsCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.EmettreAvisAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AbonnementsRolesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AlertesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.MesAbonnementsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AvisNonLusRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.MesAvisRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.AbonnementsValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AbonnementsRolesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.MesAbonnementsVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AvisNonLusVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.MesAvisVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SiteAbonnableVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.AvisAlerteIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.ParametresAlertesHorsPortee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RoleAbonneIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AccuseAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerteId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CibleAbonnement;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancAbonnements;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancAlertes;
import org.junit.jupiter.api.BeforeEach;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.AvisAlerteLu;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.AvisAlertesEmis;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancAlertes.AUJOURDHUI;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Abonnements aux alertes et avis dans l'application (VF-50, ADR 0178) : ce que chacun peut suivre, validation des cibles, rôles,
 * émission des seules alertes nouvelles sous les permissions de chaque abonné, sans doublon, lecture des avis.
 */
class AbonnementsAlertesPilotageTest {

    private static final Set<String> LECTURES = Set.of(SourceAlertes.LECTURE_INVENTAIRE, SourceAlertes.LECTURE_PRODUCTION);

    private BancAlertes alertes;
    private BancAbonnements banc;

    @BeforeEach
    void preparer() {
        alertes = new BancAlertes().toutLeTenant();
        banc = new BancAbonnements(alertes);
    }

    @Test
    void doitProposerSiteParSiteLesSeulsTypesDontJeLisLaSource() {
        // Arrange
        alertes.permissions.clear();
        alertes.limiter(SourceAlertes.LECTURE_INVENTAIRE, alertes.camp);

        // Act
        MesAbonnementsVue vue = banc.lireMiens().traiter(new MesAbonnementsRequete(alertes.locataire, BancAlertes.CHEF));

        // Assert
        assertThat(vue.cibles()).isEmpty();
        assertThat(vue.sites()).singleElement().satisfies(site -> {
            assertThat(site.id()).isEqualTo(alertes.camp);
            assertThat(site.types()).containsExactly(TypeAlerte.UTILISER_EN_PRIORITE, TypeAlerte.DATE_LIMITE,
                    TypeAlerte.INVENTAIRE_CRITIQUE, TypeAlerte.ECART);
        });
    }

    @Test
    void doitRemplacerMesCiblesPourUnSiteOuPourTousMesSites() {
        // Arrange
        RemplacerMesAbonnementsCommande commande = miennes(cible(Optional.of(alertes.camp), "DATE_LIMITE"), cible(Optional.empty(), "SURPLUS"));

        // Act
        banc.remplacerMiens().traiter(commande);

        // Assert
        MesAbonnementsVue vue = banc.lireMiens().traiter(new MesAbonnementsRequete(alertes.locataire, BancAlertes.CHEF));
        assertThat(vue.cibles()).containsExactly(new CibleAbonnement(Optional.of(alertes.camp), TypeAlerte.DATE_LIMITE),
                new CibleAbonnement(Optional.empty(), TypeAlerte.SURPLUS));
        assertThat(vue.sites()).extracting(SiteAbonnableVue::id).containsExactly(alertes.camp, alertes.cafeteria);
    }

    @Test
    void doitRendre404PourUnSiteHorsDeMaPorteeAvantToutAutreRefus() {
        // Arrange
        alertes.limiter(SourceAlertes.LECTURE_INVENTAIRE, alertes.camp);
        alertes.limiter(SourceAlertes.LECTURE_PRODUCTION, alertes.camp);
        RemplacerMesAbonnementsCommande commande = miennes(cible(Optional.of(alertes.cafeteria), "DATE_LIMITE"), cible(Optional.empty(), "?"));

        // Act & Assert
        assertThatThrownBy(() -> banc.remplacerMiens().traiter(commande)).isInstanceOf(SitePilotageIntrouvable.class);
    }

    @Test
    void doitRefuserParChampUnTypeAbsentInconnuIllisibleOuEnDouble() {
        // Arrange
        alertes.permissions.remove(SourceAlertes.LECTURE_PRODUCTION);
        RemplacerMesAbonnementsCommande commande = miennes(cible(Optional.empty(), " "), cible(Optional.empty(), "INCONNU"),
                cible(Optional.of(alertes.camp), "SURPLUS"), cible(Optional.empty(), "ECART"), cible(Optional.empty(), "ECART"),
                new CibleSaisie(Optional.empty(), Optional.empty()));

        // Act
        Throwable echec = catchThrowable(() -> banc.remplacerMiens().traiter(commande));

        // Assert
        assertThat(echec).isInstanceOf(ValidationEchouee.class)
                .extracting(refus -> ((ValidationEchouee) refus).erreurs()).isEqualTo(List.of(
                        new ErreurChamp("cibles[0].type", AbonnementsValidation.TYPE_REQUIS),
                        new ErreurChamp("cibles[1].type", "pilotage.alertes.type-invalide"),
                        new ErreurChamp("cibles[2].type", AbonnementsValidation.TYPE_ILLISIBLE),
                        new ErreurChamp("cibles[4]", AbonnementsValidation.DOUBLON),
                        new ErreurChamp("cibles[5].type", AbonnementsValidation.TYPE_REQUIS)));
        assertThat(banc.abonnements.tous(alertes.locataire)).isEmpty();
    }

    @Test
    void doitRefuserPlusDeCinquanteCibles() {
        // Arrange
        RemplacerMesAbonnementsCommande commande = new RemplacerMesAbonnementsCommande(alertes.locataire, BancAlertes.CHEF,
                IntStream.rangeClosed(0, 50).mapToObj(rang -> cible(Optional.empty(), "SURPLUS")).toList());

        // Act & Assert
        assertThatThrownBy(() -> banc.remplacerMiens().traiter(commande)).isInstanceOf(ValidationEchouee.class)
                .extracting(echec -> ((ValidationEchouee) echec).erreurs())
                .isEqualTo(List.of(new ErreurChamp("cibles", AbonnementsValidation.TROP_DE_CIBLES)));
    }

    @Test
    void doitListerLesRolesDuTenantAvecLeursCiblesEtLesSites() {
        // Arrange
        RoleTenantVue chefs = role("Chefs de cuisine");
        RoleTenantVue gerants = role("Gérants");
        banc.remplacerRole().traiter(new RemplacerAbonnementsRoleCommande(alertes.locataire, chefs.id(),
                List.of(cible(Optional.of(alertes.cafeteria), "SURPLUS")), BancAlertes.CHEF));

        // Act
        AbonnementsRolesVue vue = banc.lireRoles().traiter(new AbonnementsRolesRequete(alertes.locataire));

        // Assert
        assertThat(vue.roles()).hasSize(2);
        assertThat(vue.roles().get(0).role()).isEqualTo(chefs);
        assertThat(vue.roles().get(0).cibles()).containsExactly(new CibleAbonnement(Optional.of(alertes.cafeteria), TypeAlerte.SURPLUS));
        assertThat(vue.roles().get(1).role()).isEqualTo(gerants);
        assertThat(vue.roles().get(1).cibles()).isEmpty();
        assertThat(vue.sites()).hasSize(2);
    }

    @Test
    void doitAbonnerUnRoleATousLesTypesSansConditionDeLectureDuConfigurateur() {
        // Arrange
        RoleTenantVue chefs = role("Chefs de cuisine");
        alertes.permissions.remove(SourceAlertes.LECTURE_PRODUCTION);

        // Act
        banc.remplacerRole().traiter(new RemplacerAbonnementsRoleCommande(alertes.locataire, chefs.id(),
                List.of(cible(Optional.empty(), "SURPLUS"), cible(Optional.empty(), "BUDGET")), BancAlertes.CHEF));

        // Assert
        assertThat(banc.abonnements.tous(alertes.locataire)).singleElement()
                .satisfies(abonnement -> assertThat(abonnement.cibles()).hasSize(2));
    }

    @Test
    void doitRendreIntrouvableUnRoleInconnu() {
        // Arrange
        RemplacerAbonnementsRoleCommande inconnu = new RemplacerAbonnementsRoleCommande(alertes.locataire, UUID.randomUUID(), List.of(),
                BancAlertes.CHEF);

        // Act & Assert
        assertThatThrownBy(() -> banc.remplacerRole().traiter(inconnu)).isInstanceOf(RoleAbonneIntrouvable.class);
    }

    @Test
    void doitRendreIntrouvableUnSiteInconnuDuTenantPourUnRole() {
        // Arrange
        RemplacerAbonnementsRoleCommande siteInconnu = new RemplacerAbonnementsRoleCommande(alertes.locataire, role("Chefs de cuisine").id(),
                List.of(cible(Optional.of(UUID.randomUUID()), "SURPLUS")), BancAlertes.CHEF);

        // Act & Assert
        assertThatThrownBy(() -> banc.remplacerRole().traiter(siteInconnu)).isInstanceOf(SitePilotageIntrouvable.class);
    }

    @Test
    void doitRefuserLesAbonnementsDeRoleAUneConfigurationLimiteeAUnSite() {
        // Arrange
        RemplacerAbonnementsRoleCommande valide = new RemplacerAbonnementsRoleCommande(alertes.locataire, role("Chefs de cuisine").id(),
                List.of(), BancAlertes.CHEF);
        alertes.limiter("pilotage.alertes.configurer", alertes.camp);

        // Act & Assert
        assertThatThrownBy(() -> banc.remplacerRole().traiter(valide)).isInstanceOf(ParametresAlertesHorsPortee.class);
    }

    @Test
    void doitAviserUneFoisChaqueAlerteNouvelleCouverteParMesCibles() {
        // Arrange
        perime(alertes.camp, "Farine tout usage");
        perime(alertes.cafeteria, "Riz");
        banc.permissionsParSujet.put("chef", BancAbonnements.lecteur(LECTURES, Optional.empty()));
        banc.remplacerMiens().traiter(miennes(cible(Optional.of(alertes.camp), "DATE_LIMITE")));

        // Act
        int premier = banc.emettre().traiter(new EmettreAvisAlertesCommande(alertes.locataire));

        // Assert
        assertThat(premier).isEqualTo(1);
        MesAvisVue mes = banc.mesAvis().traiter(new MesAvisRequete(alertes.locataire, BancAlertes.CHEF, new Pagination(1, 20)));
        assertThat(mes.nonLus()).isEqualTo(1);
        assertThat(mes.page().elements()).singleElement().satisfies(vue -> {
            assertThat(vue.nomSite()).contains("Camp Lac-Vert");
            assertThat(vue.avis().objet().type()).isEqualTo(TypeAlerte.DATE_LIMITE);
            assertThat(vue.avis().lien()).isEqualTo("/alertes?site=" + alertes.camp + "&type=DATE_LIMITE");
        });
    }

    @Test
    void doitNePasAviserDeuxFoisLaMemeAlerte() {
        // Arrange
        perime(alertes.camp, "Farine tout usage");
        banc.permissionsParSujet.put("chef", BancAbonnements.lecteur(LECTURES, Optional.empty()));
        banc.remplacerMiens().traiter(miennes(cible(Optional.of(alertes.camp), "DATE_LIMITE")));
        banc.emettre().traiter(new EmettreAvisAlertesCommande(alertes.locataire));

        // Act
        int second = banc.emettre().traiter(new EmettreAvisAlertesCommande(alertes.locataire));

        // Assert
        assertThat(second).isZero();
    }

    @Test
    void doitPublierLesSeulsDestinatairesDAvisAjoutesPourLeurResumeParCourriel() {
        // Arrange
        perime(alertes.camp, "Farine tout usage");
        banc.permissionsParSujet.put("chef", BancAbonnements.lecteur(LECTURES, Optional.empty()));
        banc.remplacerMiens().traiter(miennes(cible(Optional.of(alertes.camp), "DATE_LIMITE")));
        banc.emettre().traiter(new EmettreAvisAlertesCommande(alertes.locataire));

        // Act
        banc.emettre().traiter(new EmettreAvisAlertesCommande(alertes.locataire));

        // Assert
        assertThat(banc.publies).containsExactly(new AvisAlertesEmis(alertes.locataire, Set.of("chef")));
    }

    @Test
    void doitTaireUneAlerteDejaAccuseeEtUnTypeNonSuivi() {
        // Arrange
        perime(alertes.camp, "Farine tout usage");
        banc.permissionsParSujet.put("chef", BancAbonnements.lecteur(LECTURES, Optional.empty()));
        String cle = alertes.alertes().traiter(new AlertesRequete(
                alertes.locataire, new AlertesRequete.Filtres(
                Optional.empty(), Optional.of("DATE_LIMITE"), Optional.empty(), Optional.empty()), new Pagination(1, 20)))
                .page().elements().getFirst().alerte().cle();
        alertes.accuses.ajouter(alertes.locataire, new AccuseAlerte(UUID.randomUUID(), new AccuseAlerte.Cible(cle, alertes.camp),
                EtatAlerte.VUE, Optional.empty(), BancAlertes.CHEF, alertes.horloge.maintenant()));
        banc.remplacerMiens().traiter(miennes(cible(Optional.empty(), "DATE_LIMITE"), cible(Optional.empty(), "SURPLUS")));

        // Act
        int ajoutes = banc.emettre().traiter(new EmettreAvisAlertesCommande(alertes.locataire));

        // Assert
        assertThat(ajoutes).isZero();
    }

    @Test
    void doitAviserLesMembresDUnRoleSousLeursPropresPermissionsEnUnCalculParJeuDePermissions() {
        // Arrange
        perime(alertes.camp, "Farine tout usage");
        perime(alertes.cafeteria, "Riz");
        RoleTenantVue chefs = role("Chefs de cuisine");
        banc.membres.put(chefs.id(), Set.of("chef-a", "chef-b", "chef-camp"));
        banc.permissionsParSujet.put("chef-a", BancAbonnements.lecteur(LECTURES, Optional.empty()));
        banc.permissionsParSujet.put("chef-b", BancAbonnements.lecteur(LECTURES, Optional.empty()));
        banc.permissionsParSujet.put("chef-camp", BancAbonnements.lecteur(LECTURES, Optional.of(Set.of(alertes.camp))));
        banc.remplacerRole().traiter(new RemplacerAbonnementsRoleCommande(alertes.locataire, chefs.id(),
                List.of(cible(Optional.empty(), "DATE_LIMITE")), BancAlertes.CHEF));
        banc.remplacerMiens().traiter(miennes(cible(Optional.empty(), "DATE_LIMITE")));

        // Act
        int ajoutes = banc.emettre().traiter(new EmettreAvisAlertesCommande(alertes.locataire));

        // Assert
        assertThat(ajoutes).isEqualTo(5);
        assertThat(banc.calculs).isEqualTo(3);
        assertThat(nonLus("chef-a")).isEqualTo(2);
        assertThat(nonLus("chef-camp")).isEqualTo(1);
        assertThat(nonLus("chef")).isZero();
    }

    @Test
    void doitNeRienCalculerSansAbonne() {
        // Arrange
        perime(alertes.camp, "Farine tout usage");

        // Act
        int sansAbonne = banc.emettre().traiter(new EmettreAvisAlertesCommande(alertes.locataire));

        // Assert
        assertThat(sansAbonne).isZero();
        assertThat(banc.calculs).isZero();
    }

    @Test
    void doitOublierUnRoleSansMembre() {
        // Arrange
        perime(alertes.camp, "Farine tout usage");
        banc.remplacerRole().traiter(new RemplacerAbonnementsRoleCommande(alertes.locataire, role("Rôle sans membre").id(),
                List.of(cible(Optional.empty(), "DATE_LIMITE")), BancAlertes.CHEF));

        // Act
        int sansMembre = banc.emettre().traiter(new EmettreAvisAlertesCommande(alertes.locataire));

        // Assert
        assertThat(sansMembre).isZero();
        assertThat(banc.calculs).isZero();
    }

    @Test
    void doitBornerLesAvisDUnPassageParDestinataire() {
        // Arrange
        surAbondance();

        // Act
        int premier = banc.emettre().traiter(new EmettreAvisAlertesCommande(alertes.locataire));

        // Assert
        assertThat(premier).isEqualTo(EmettreAvisAlertesGestionnaire.AVIS_PAR_DESTINATAIRE);
    }

    @Test
    void doitServirLeResteAuPassageSuivant() {
        // Arrange
        surAbondance();
        banc.emettre().traiter(new EmettreAvisAlertesCommande(alertes.locataire));

        // Act
        int second = banc.emettre().traiter(new EmettreAvisAlertesCommande(alertes.locataire));

        // Assert
        assertThat(second).isEqualTo(1);
    }

    /** Une alerte de plus que ce qu'un passage avise à un destinataire, toutes suivies par le chef. */
    private void surAbondance() {
        IntStream.range(0, EmettreAvisAlertesGestionnaire.AVIS_PAR_DESTINATAIRE + 1)
                .forEach(rang -> perime(alertes.camp, "Denrée " + rang));
        banc.permissionsParSujet.put("chef", BancAbonnements.lecteur(LECTURES, Optional.empty()));
        banc.remplacerMiens().traiter(miennes(cible(Optional.empty(), "DATE_LIMITE")));
    }

    @Test
    void doitMarquerMonAvisLuEtRefuserCeluiDAutrui() {
        // Arrange
        AvisAlerte avis = new AvisAlerte(UUID.randomUUID(), "chef", new AvisAlerte.Objet("A", TypeAlerte.SURPLUS, UUID.randomUUID()),
                alertes.horloge.maintenant(), Optional.empty());
        banc.avis.emettre(alertes.locataire, List.of(avis));
        MarquerAvisLuCommande dAutrui = new MarquerAvisLuCommande(alertes.locataire, new Acteur("gerant"), new AvisAlerteId(avis.id()));

        // Act
        banc.marquer().traiter(new MarquerAvisLuCommande(alertes.locataire, BancAlertes.CHEF, new AvisAlerteId(avis.id())));

        // Assert
        MesAvisVue mes = banc.mesAvis().traiter(new MesAvisRequete(alertes.locataire, BancAlertes.CHEF, new Pagination(1, 20)));
        assertThat(mes.nonLus()).isZero();
        assertThat(mes.page().elements()).singleElement().satisfies(vue -> {
            assertThat(vue.avis().estLu()).isTrue();
            assertThat(vue.nomSite()).isEmpty();
        });
        assertThatThrownBy(() -> banc.marquer().traiter(dAutrui)).isInstanceOf(AvisAlerteIntrouvable.class);
    }

    @Test
    void doitPublierLaLectureDeMonAvisPourLeCompteurDeMesAutresOnglets() {
        // Arrange
        AvisAlerte avis = new AvisAlerte(UUID.randomUUID(), "chef", new AvisAlerte.Objet("A", TypeAlerte.SURPLUS, UUID.randomUUID()),
                alertes.horloge.maintenant(), Optional.empty());
        banc.avis.emettre(alertes.locataire, List.of(avis));

        // Act
        banc.marquer().traiter(new MarquerAvisLuCommande(alertes.locataire, BancAlertes.CHEF, new AvisAlerteId(avis.id())));

        // Assert
        assertThat(banc.publies).containsExactly(new AvisAlerteLu(alertes.locataire, BancAlertes.CHEF.sujet()));
    }

    @Test
    void doitAccepterSansRienPublierLaLectureDUnAvisDejaLu() {
        // Arrange
        AvisAlerte avis = new AvisAlerte(UUID.randomUUID(), "chef", new AvisAlerte.Objet("A", TypeAlerte.SURPLUS, UUID.randomUUID()),
                alertes.horloge.maintenant(), Optional.empty());
        banc.avis.emettre(alertes.locataire, List.of(avis));
        MarquerAvisLuCommande lecture = new MarquerAvisLuCommande(alertes.locataire, BancAlertes.CHEF, new AvisAlerteId(avis.id()));
        banc.marquer().traiter(lecture);
        banc.publies.clear();

        // Act
        Throwable refus = catchThrowable(() -> banc.marquer().traiter(lecture));

        // Assert
        assertThat(refus).isNull();
        assertThat(banc.publies).isEmpty();
    }

    @Test
    void doitNeRienPublierQuandLAvisEstIntrouvable() {
        // Arrange
        MarquerAvisLuCommande inconnu = new MarquerAvisLuCommande(alertes.locataire, BancAlertes.CHEF, new AvisAlerteId(UUID.randomUUID()));

        // Act
        Throwable refus = catchThrowable(() -> banc.marquer().traiter(inconnu));

        // Assert
        assertThat(refus).isInstanceOf(AvisAlerteIntrouvable.class);
        assertThat(banc.publies).isEmpty();
    }

    @Test
    void doitCompterMesSeulsAvisNonLusPourLEnTete() {
        // Arrange
        UUID site = UUID.randomUUID();
        AvisAlerte lu = new AvisAlerte(UUID.randomUUID(), "chef", new AvisAlerte.Objet("A", TypeAlerte.SURPLUS, site),
                alertes.horloge.maintenant(), Optional.empty());
        banc.avis.emettre(alertes.locataire, List.of(lu,
                new AvisAlerte(UUID.randomUUID(), "chef", new AvisAlerte.Objet("B", TypeAlerte.SURPLUS, site), alertes.horloge.maintenant(),
                        Optional.empty()),
                new AvisAlerte(UUID.randomUUID(), "gerant", new AvisAlerte.Objet("A", TypeAlerte.SURPLUS, site),
                        alertes.horloge.maintenant(), Optional.empty())));
        banc.marquer().traiter(new MarquerAvisLuCommande(alertes.locataire, BancAlertes.CHEF, new AvisAlerteId(lu.id())));

        // Act
        AvisNonLusVue vue = banc.avisNonLus().traiter(new AvisNonLusRequete(alertes.locataire, BancAlertes.CHEF));

        // Assert
        assertThat(vue.nonLus()).isEqualTo(1);
        assertThat(banc.avisNonLus().traiter(new AvisNonLusRequete(new LocataireId(UUID.randomUUID()), BancAlertes.CHEF)).nonLus())
                .isZero();
    }

    @Test
    void doitRefuserUnCompteDAvisNonLusNegatif() {
        // Act & Assert
        assertThatThrownBy(() -> new AvisNonLusVue(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitRefuserUneRequeteDAvisNonLusSansLecteur() {
        // Act & Assert
        assertThatThrownBy(() -> new AvisNonLusRequete(alertes.locataire, null)).isInstanceOf(NullPointerException.class);
    }

    private long nonLus(String sujet) {
        return banc.mesAvis().traiter(new MesAvisRequete(alertes.locataire, new Acteur(sujet), new Pagination(1, 20))).nonLus();
    }

    private void perime(UUID site, String nom) {
        alertes.ajouter(alertes.inventaire.lots, site, alertes.echeance(nom, AUJOURDHUI.minusDays(1), "2", Optional.of(alertes.kg)));
    }

    private RoleTenantVue role(String nom) {
        RoleTenantVue role = new RoleTenantVue(UUID.randomUUID(), nom);
        banc.roles.add(role);
        return role;
    }

    private RemplacerMesAbonnementsCommande miennes(CibleSaisie... cibles) {
        return new RemplacerMesAbonnementsCommande(alertes.locataire, BancAlertes.CHEF, List.of(cibles));
    }

    private static CibleSaisie cible(Optional<UUID> site, String type) {
        return new CibleSaisie(site, Optional.of(type));
    }
}
