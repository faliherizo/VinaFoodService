package ca.vinaitsolution.vinafoodservice.traiteur.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.RemplacerParametresTraiteurCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ReferencesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.DemandeRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.DemandesSiteRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.LireParametresTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.ListerMetsTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.MesDemandesRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.RechercherDenreesTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.ReferencesTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.EnvironnementTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.EstimationCout;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.LectureBesoin;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.PorteeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.PreparationProposition;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.DeciderDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.critere.CriteresDemandes;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeExamineeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeSiteVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DenreeTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.MaDemandeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.MetsTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ParametresTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ReferencesTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.SiteTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.EtatDemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.PermissionTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TexteBorne;
import ca.vinaitsolution.vinafoodservice.traiteur.doublure.BancTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.RESIDENT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Lectures du traiteur : référentiels, mes demandes, demandes du site, détail, catalogues et paramètres (VF-30, EF-57). */
class RequetesTraiteurTest {

    private static final Pagination PREMIERE = new Pagination(1, 20);

    private final BancTraiteur banc = new BancTraiteur();

    @Test
    void doitRendreLesReferentielsEtLesSitesOuvertsDeLaPortee() {
        // Arrange
        banc.sources.fermer("Camp fermé");
        SiteId voisin = banc.sources.ouvrir("Résidence Sud");
        SiteId lu = banc.sources.ouvrir("Résidence Est");
        banc.restreindre(PermissionTraiteur.DEMANDER.code(), banc.residence);
        banc.restreindre(PermissionTraiteur.LIRE.code(), lu);

        // Act
        ReferencesTraiteurVue vue = banc.references().traiter(new ReferencesTraiteurRequete(banc.locataire));

        // Assert
        assertThat(vue.typesTraiteur()).extracting(reference -> reference.id()).containsExactly(banc.buffet);
        assertThat(vue.unites()).hasSize(1);
        assertThat(vue.sites()).extracting(SiteTraiteurVue::id).containsExactly(banc.residence.valeur(), lu.valeur())
                .doesNotContain(voisin.valeur());
        assertThat(vue.delaiMinimalHeures()).isEqualTo(72);
        assertThat(vue.cataloguesManquants()).isEmpty();
    }

    @Test
    void doitNommerLesCataloguesNonDesignesEtLeDelaiParametre() {
        // Arrange
        BancTraiteur vierge = new BancTraiteur();
        BancTraiteur autre = new BancTraiteur();
        vierge.parametrer().traiter(new RemplacerParametresTraiteurCommande(vierge.locataire, VersionAgregat.INITIALE, 24, false,
                CHEF));
        ReferencesTraiteur aucun = (locataire, role) -> Optional.empty();

        // Act
        ReferencesTraiteurVue vue = new ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire
                .ReferencesTraiteurGestionnaire(aucun, autre.sources, vierge.portee, vierge.demandes)
                .traiter(new ReferencesTraiteurRequete(vierge.locataire));

        // Assert
        assertThat(vue.cataloguesManquants()).containsExactly(ReferencesTraiteur.ROLE_TYPES, ReferencesTraiteur.ROLE_UNITES);
        assertThat(vue.typesTraiteur()).isEmpty();
        assertThat(vue.delaiMinimalHeures()).isEqualTo(24);
    }

    @Test
    void doitListerMesDemandesAvecLeNomDuSite() {
        // Arrange
        deposee(banc.residence);
        deposee(new SiteId(UUID.randomUUID()));

        // Act
        Page<MaDemandeVue> page = banc.mesDemandes().traiter(new MesDemandesRequete(banc.locataire, RESIDENT, PREMIERE));

        // Assert
        assertThat(page.elements()).extracting(MaDemandeVue::nomSite).containsExactlyInAnyOrder("Résidence Nord", "");
        assertThat(banc.mesDemandes().traiter(new MesDemandesRequete(banc.locataire, new Acteur("voisin"), PREMIERE)).total()).isZero();
    }

    @Test
    void doitListerLesDemandesDuSiteAvecLeNomDuDemandeur() {
        // Arrange
        deposee(banc.residence);
        DemandeTraiteur refusee = deposee(banc.residence);
        refusee.refuser(new TexteBorne("Complet"), CHEF, TraiteurFabrique.MAINTENANT);
        banc.demandes.enregistrer(refusee);
        banc.noms.put(RESIDENT.sujet(), "Résidente fictive");

        // Act
        Page<DemandeSiteVue> page = banc.demandesSite().traiter(new DemandesSiteRequete(banc.locataire,
                Optional.of(banc.residence.valeur()), List.of("SOUMISE"), PREMIERE));

        // Assert
        assertThat(page.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.demandeur()).contains("Résidente fictive");
            assertThat(vue.demande().etat()).isEqualTo("SOUMISE");
        });
        assertThat(banc.demandesSite().traiter(new DemandesSiteRequete(banc.locataire, Optional.of(banc.residence.valeur()), null,
                PREMIERE)).total()).isEqualTo(2);
    }

    @Test
    void doitExigerUnSiteEtDesEtatsConnus() {
        // Arrange
        DemandesSiteRequete requete = new DemandesSiteRequete(banc.locataire, Optional.empty(), List.of("SOUMISE", "PERDUE"), PREMIERE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.demandesSite().traiter(requete))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("siteId", "traiteur.site-requis"), new ErreurChamp("etats", "traiteur.etat-inconnu"));
    }

    @Test
    void doitTaireUnSiteHorsDeLaPortee() {
        // Arrange
        banc.restreindre(PermissionTraiteur.LIRE.code());
        DemandesSiteRequete requete = new DemandesSiteRequete(banc.locataire, Optional.of(banc.residence.valeur()), List.of(), PREMIERE);

        // Act & Assert
        assertThatExceptionOfType(SiteIntrouvable.class).isThrownBy(() -> banc.demandesSite().traiter(requete));
    }

    @Test
    void doitDetaillerUneDemandeAvecSonCout() {
        // Arrange
        DemandeTraiteur acceptee = deposee(banc.residence);
        acceptee.accepter(TraiteurFabrique.acceptation(TraiteurFabrique.mets(banc.pouding, "18")), CHEF, TraiteurFabrique.MAINTENANT,
                Optional.empty());
        banc.demandes.enregistrer(acceptee);

        // Act
        DemandeExamineeVue vue = banc.demande().traiter(new DemandeRequete(banc.locataire, acceptee.identite().id()));

        // Assert
        assertThat(vue.detail().cout()).hasValueSatisfying(cout -> assertThat(cout.montant()).contains(new BigDecimal("21.60")));
        assertThat(vue.detail().proposition()).hasSize(1);
        assertThat(vue.detail().historique()).hasSize(2);
        assertThat(vue.demandeur()).isEmpty();
    }

    @Test
    void doitMasquerLeCoutSansLaPermissionDeLeLire() {
        // Arrange
        DemandeTraiteur acceptee = deposee(banc.residence);
        acceptee.accepter(TraiteurFabrique.acceptation(), CHEF, TraiteurFabrique.MAINTENANT, Optional.empty());
        banc.demandes.enregistrer(acceptee);
        banc.restreindre(CoutsTraiteur.PERMISSION_LECTURE);

        // Act
        DemandeExamineeVue vue = banc.demande().traiter(new DemandeRequete(banc.locataire, acceptee.identite().id()));

        // Assert
        assertThat(vue.detail().cout()).isEmpty();
        assertThat(vue.detail().proposition()).hasSize(1);
    }

    @Test
    void doitTaireLeDetailDUneDemandeHorsDeLaPortee() {
        // Arrange
        DemandeTraiteur demande = deposee(banc.residence);
        banc.restreindre(PermissionTraiteur.LIRE.code());
        DemandeRequete requete = new DemandeRequete(banc.locataire, demande.identite().id());

        // Act & Assert
        assertThatExceptionOfType(DemandeIntrouvable.class).isThrownBy(() -> banc.demande().traiter(requete));
    }

    @Test
    void doitListerLesMetsActifs() {
        // Act
        Page<MetsTraiteurVue> page = banc.mets().traiter(new ListerMetsTraiteurRequete(banc.locataire, PREMIERE));

        // Assert
        assertThat(page.elements()).extracting(MetsTraiteurVue::nom).containsExactly("Pouding");
    }

    @Test
    void doitRechercherLesDenreesActives() {
        // Act
        List<DenreeTraiteurVue> denrees = banc.denrees().traiter(new RechercherDenreesTraiteurRequete(banc.locataire, " Lai "));

        // Assert
        assertThat(denrees).extracting(DenreeTraiteurVue::id).containsExactly(banc.lait);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {" a ", "123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012"})
    void doitBornerLeTexteDeRecherche(String texte) {
        // Arrange
        RechercherDenreesTraiteurRequete requete = new RechercherDenreesTraiteurRequete(banc.locataire, texte);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.denrees().traiter(requete))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("texte", "traiteur.denree.texte-invalide"));
    }

    @Test
    void doitLireLeDelaiParDefautPuisLeDelaiParametre() {
        // Arrange
        ParametresTraiteurVue parDefaut = banc.lireParametres().traiter(new LireParametresTraiteurRequete(banc.locataire));

        // Act
        ParametresTraiteurVue remplaces = banc.parametrer().traiter(new RemplacerParametresTraiteurCommande(banc.locataire,
                new VersionAgregat(parDefaut.version()), 48, true, CHEF));

        // Assert
        assertThat(parDefaut).isEqualTo(new ParametresTraiteurVue(72, false, 0));
        assertThat(remplaces).isEqualTo(new ParametresTraiteurVue(48, true, 1));
        assertThat(banc.lireParametres().traiter(new LireParametresTraiteurRequete(banc.locataire))).isEqualTo(remplaces);
    }

    @Test
    void doitRefuserUnDelaiHorsBornes() {
        // Arrange
        RemplacerParametresTraiteurCommande commande = new RemplacerParametresTraiteurCommande(banc.locataire, VersionAgregat.INITIALE,
                721, false, CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.parametrer().traiter(commande));
    }

    @Test
    void doitExigerDesCriteresAvecAuMoinsUnEtat() {
        // Arrange
        SiteId site = banc.residence;

        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new CriteresDemandes(site, Set.of()));
    }

    @Test
    void doitRefuserDesServicesIncomplets() {
        // Arrange
        List<Runnable> constructions = List.of(
                () -> new EnvironnementTraiteur(null, UUID::randomUUID, evenement -> { }, banc.unite),
                () -> new EnvironnementTraiteur(banc.horloge, null, evenement -> { }, banc.unite),
                () -> new EnvironnementTraiteur(banc.horloge, UUID::randomUUID, null, banc.unite),
                () -> new EnvironnementTraiteur(banc.horloge, UUID::randomUUID, evenement -> { }, null),
                () -> new PorteeTraiteur(null, banc.sources),
                () -> new PorteeTraiteur(banc.portee, null),
                () -> new LectureBesoin(null, banc.demandes, banc.horloge),
                () -> new LectureBesoin(banc.sources, null, banc.horloge),
                () -> new LectureBesoin(banc.sources, banc.demandes, null),
                () -> new PreparationProposition(null, banc.sources.denrees()),
                () -> new PreparationProposition(banc.sources.mets(), null),
                () -> new EstimationCout(null),
                () -> new DeciderDemandeGestionnaire.Services(null, new EstimationCout(banc.sources)),
                () -> new DeciderDemandeGestionnaire.Services(banc.preparation(), null),
                () -> new CriteresDemandes(null, Set.of(EtatDemandeTraiteur.SOUMISE)));

        // Act
        long refus = constructions.stream().filter(RequetesTraiteurTest::echoueSurNul).count();

        // Assert
        assertThat(refus).isEqualTo(15);
    }

    @Test
    void doitRefuserUnSiteSansNom() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new SiteTraiteurVue(UUID.randomUUID(), null, null, true));
    }

    private DemandeTraiteur deposee(SiteId site) {
        DemandeTraiteur demande = TraiteurFabrique.demande(banc.locataire, site);
        banc.demandes.enregistrer(demande);
        return banc.demandes.charger(banc.locataire, demande.identite().id()).orElseThrow();
    }

    private static boolean echoueSurNul(Runnable construction) {
        try {
            construction.run();
            return false;
        } catch (NullPointerException refus) {
            return true;
        }
    }

}
