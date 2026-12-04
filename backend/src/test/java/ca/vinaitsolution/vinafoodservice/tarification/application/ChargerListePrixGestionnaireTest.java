package ca.vinaitsolution.vinafoodservice.tarification.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.ChargerListePrixCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.ChargerListePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.FichiersListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixEnVigueur;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixChargeeVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ChargementEnCours;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ErreurLigne;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.LigneSaisie;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SourcePrix;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.ListePrixRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.ParametresTarificationRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.PorteeTarificationFixe;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.SerialisationChargementsMemoire;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Chargement d'une liste de prix sur doublures (VF-03, CA-1 à CA-6) : saisie, contrôle des lignes, seuil du tenant, portée. */
class ChargerListePrixGestionnaireTest {

    private static final UUID ID = UUID.randomUUID();
    private static final byte[] CONTENU = new byte[] {1};

    private final LocataireId locataire = TarificationFabrique.locataire();
    private final ListePrixRepositoryMemoire listes = new ListePrixRepositoryMemoire();
    private final ParametresTarificationRepositoryMemoire parametres = new ParametresTarificationRepositoryMemoire();
    private final CatalogueTarificationFixe catalogue = new CatalogueTarificationFixe();
    private SerialisationChargementsMemoire serialisation = new SerialisationChargementsMemoire();

    @Test
    void doitAppliquerUneListeSansPrixAnterieur() {
        // Arrange
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(saisie(1, "DN-1", "4,5"), saisie(2, "DN-2", "7"));

        // Act
        ListePrixChargeeVue vue = gestionnaire.traiter(commande(Optional.of(TarificationFabrique.AUJOURDHUI)));

        // Assert
        assertThat(vue).isEqualTo(new ListePrixChargeeVue(ID, "APPLIQUEE", 2, 0, 0));
    }

    @Test
    void doitEnregistrerLaListeDuFournisseurChargeeDepuisUnFichier() {
        // Arrange
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(saisie(1, "DN-1", "4,5"));
        LocalDate demain = TarificationFabrique.AUJOURDHUI.plusDays(1);

        // Act
        gestionnaire.traiter(commande(Optional.of(demain)));

        // Assert
        assertThat(listes.charger(locataire, new ListePrixId(ID))).get().extracting(l -> l.entete().provenance(),
                l -> l.entete().chargement(), ListePrix::revision, l -> l.lignes().size()).containsExactly(
                new ListePrix.Provenance(CatalogueTarificationFixe.FOURNISSEUR, demain, SourcePrix.FICHIER),
                new ListePrix.Chargement(TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT),
                Revision.initiale(TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT), 1);
    }

    @Test
    void doitAppliquerLeSeuilParDefautSansParametresEnregistres() {
        // Arrange
        catalogue.enVigueur(CatalogueTarificationFixe.DN_1, "10");
        catalogue.enVigueur(CatalogueTarificationFixe.DN_2, "10");
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(saisie(1, "DN-1", "12"), saisie(2, "DN-2", "13"));

        // Act
        ListePrixChargeeVue vue = gestionnaire.traiter(commande(Optional.of(TarificationFabrique.AUJOURDHUI)));

        // Assert
        assertThat(vue).isEqualTo(new ListePrixChargeeVue(ID, "EN_EXAMEN", 2, 1, 0));
    }

    @Test
    void doitAppliquerLeSeuilEnregistreDuTenant() {
        // Arrange
        parametres.enregistrer(TarificationFabrique.parametres(locataire, 10), VersionAgregat.INITIALE);
        catalogue.enVigueur(CatalogueTarificationFixe.DN_1, "10");
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(saisie(1, "DN-1", "11.5"));

        // Act
        ListePrixChargeeVue vue = gestionnaire.traiter(commande(Optional.of(TarificationFabrique.AUJOURDHUI)));

        // Assert
        assertThat(vue).isEqualTo(new ListePrixChargeeVue(ID, "EN_EXAMEN", 1, 1, 0));
    }

    @Test
    void doitRejeterLaListeEntiereDontUneLigneEstEnErreur() {
        // Arrange
        ErreurLigne guillemets = new ErreurLigne(Optional.empty(), "integration.ligne.guillemets");
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(saisie(1, "DN-1", "4"), saisie(2, "DN-9", "4"),
                new LigneSaisie(3, "", "", Optional.of(guillemets)));

        // Act
        ListePrixChargeeVue vue = gestionnaire.traiter(commande(Optional.of(TarificationFabrique.AUJOURDHUI)));

        // Assert
        assertThat(vue).isEqualTo(new ListePrixChargeeVue(ID, "REJETEE", 3, 0, 2));
    }

    @Test
    void doitNeChercherQueLesArticlesDesLignesLisiblesEtLeursPrixALaDateDeLaListe() {
        // Arrange
        ErreurLigne formule = new ErreurLigne(Optional.of("code_produit"), "integration.ligne.formule");
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(saisie(1, "DN-1", "4"), saisie(2, "DN-9", "4"),
                new LigneSaisie(3, "=DN-2", "4", Optional.of(formule)));
        LocalDate hier = TarificationFabrique.AUJOURDHUI.minusDays(1);

        // Act
        gestionnaire.traiter(commande(Optional.of(hier)));

        // Assert
        assertThat(catalogue).extracting(CatalogueTarificationFixe::codesDemandes, CatalogueTarificationFixe::articlesDemandes,
                CatalogueTarificationFixe::jourDemande)
                .containsExactly(Set.of("DN-1", "DN-9"), Set.of(CatalogueTarificationFixe.DN_1.article()), hier);
    }

    @Test
    void doitControlerEtAjouterSousLeVerrouDuFournisseur() {
        // Arrange
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(saisie(1, "DN-1", "4,5"));

        // Act
        gestionnaire.traiter(commande(Optional.of(TarificationFabrique.AUJOURDHUI)));

        // Assert
        assertThat(serialisation.demandes()).containsExactly(
                SerialisationChargementsMemoire.couple(locataire, CatalogueTarificationFixe.FOURNISSEUR));
    }

    @Test
    void doitLireLesPrixEnVigueurSousLeVerrouDuFournisseur() {
        // Arrange
        List<Boolean> verrouTenu = new ArrayList<>();
        PrixEnVigueur espion = (tenant, articles, jour) -> {
            verrouTenu.add(serialisation.estTenu(tenant, CatalogueTarificationFixe.FOURNISSEUR));
            return catalogue.prix(tenant, articles, jour);
        };
        ChargerListePrixGestionnaire gestionnaire = new ChargerListePrixGestionnaire(ouvert(),
                new ChargerListePrixGestionnaire.Sources(contenu -> List.of(saisie(1, "DN-1", "4,5")), new ReferencesTarificationFixes(),
                        catalogue, espion),
                new ChargerListePrixGestionnaire.Ecriture(listes, parametres, () -> ID, new HorlogeReglable(TarificationFabrique.INSTANT)),
                serialisation);

        // Act
        gestionnaire.traiter(commande(Optional.of(TarificationFabrique.AUJOURDHUI)));

        // Assert
        assertThat(verrouTenu).containsExactly(true);
    }

    @Test
    void doitRefuserUnFichierSansPrendreLeVerrou() {
        // Arrange
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(ouvert(), contenu -> {
            throw ValidationEchouee.surLeChamp("fichier", "integration.fichier.entete");
        });

        // Act
        catchThrowable(() -> gestionnaire.traiter(commande(Optional.of(TarificationFabrique.AUJOURDHUI))));

        // Assert
        assertThat(serialisation.demandes()).isEmpty();
    }

    @Test
    void doitNeRienAjouterQuandUnAutreChargementDuFournisseurTientLeVerrou() {
        // Arrange
        serialisation = new SerialisationChargementsMemoire(Duration.ofMillis(1));
        serialisation.occuper(locataire, CatalogueTarificationFixe.FOURNISSEUR);
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(saisie(1, "DN-1", "4,5"));

        // Act
        Throwable leve = catchThrowable(() -> gestionnaire.traiter(commande(Optional.of(TarificationFabrique.AUJOURDHUI))));

        // Assert
        assertThat(leve).isInstanceOf(ChargementEnCours.class);
        assertThat(listes.charger(locataire, new ListePrixId(ID))).isEmpty();
    }

    @Test
    void doitRendreLesErreursDeSaisieAvecCellesDuFichier() {
        // Arrange
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(ouvert(), contenu -> {
            throw ValidationEchouee.surLeChamp("fichier", "integration.fichier.entete");
        });
        ChargerListePrixCommande commande = new ChargerListePrixCommande(locataire, new ChargerListePrixCommande.Saisie(Optional.empty(),
                Optional.empty(), CONTENU), TarificationFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class)).containsExactly(
                        new ErreurChamp("fournisseurId", "tarification.liste.fournisseur-inconnu"),
                        new ErreurChamp("enVigueurLe", "tarification.liste.date-hors-bornes"),
                        new ErreurChamp("fichier", "integration.fichier.entete"));
    }

    @Test
    void doitRefuserUnFournisseurQuiNEstPasUnFournisseurDuTenant() {
        // Arrange
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(saisie(1, "DN-1", "4"));
        ChargerListePrixCommande commande = new ChargerListePrixCommande(locataire, new ChargerListePrixCommande.Saisie(
                Optional.of(ReferencesTarificationFixes.CAMP.id()), Optional.of(TarificationFabrique.AUJOURDHUI), CONTENU),
                TarificationFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fournisseurId", "tarification.liste.fournisseur-inconnu"));
    }

    @ParameterizedTest
    @ValueSource(longs = {-366, 366})
    void doitAdmettreUneDateAuPlusAUnAnEtUnJour(long jours) {
        // Arrange
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(saisie(1, "DN-1", "4"));

        // Act
        ListePrixChargeeVue vue = gestionnaire.traiter(commande(Optional.of(TarificationFabrique.AUJOURDHUI.plusDays(jours))));

        // Assert
        assertThat(vue.etat()).isEqualTo("APPLIQUEE");
    }

    @ParameterizedTest
    @ValueSource(longs = {-367, 367})
    void doitRefuserUneDateHorsBornes(long jours) {
        // Arrange
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(saisie(1, "DN-1", "4"));
        ChargerListePrixCommande commande = commande(Optional.of(TarificationFabrique.AUJOURDHUI.plusDays(jours)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("enVigueurLe", "tarification.liste.date-hors-bornes"));
    }

    @Test
    void doitExigerLaPermissionDeCharger() {
        // Arrange
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(PorteeTarificationFixe.fermeeA(PermissionTarification.CHARGER),
                contenu -> List.of(saisie(1, "DN-1", "4")));
        ChargerListePrixCommande commande = commande(Optional.of(TarificationFabrique.AUJOURDHUI));

        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitLaisserUnFournisseurChargerSaPropreListe() {
        // Arrange
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(PorteeTarificationFixe.duFournisseur(CatalogueTarificationFixe.FOURNISSEUR),
                contenu -> List.of(saisie(1, "DN-1", "4")));

        // Act
        ListePrixChargeeVue vue = gestionnaire.traiter(commande(Optional.of(TarificationFabrique.AUJOURDHUI)));

        // Assert
        assertThat(vue.etat()).isEqualTo("APPLIQUEE");
    }

    @Test
    void doitRefuserAUnFournisseurLaListeDUnAutreAvantDeLireLeFichier() {
        // Arrange
        List<byte[]> lus = new ArrayList<>();
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(PorteeTarificationFixe.duFournisseur(TarificationFabrique.fournisseur()),
                contenu -> {
                    lus.add(contenu);
                    return List.of();
                });
        ChargerListePrixCommande commande = commande(Optional.of(TarificationFabrique.AUJOURDHUI));

        // Act
        Throwable refus = catchThrowable(() -> gestionnaire.traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(TarificationHorsPortee.class);
        assertThat(lus).isEmpty();
        assertThat(listes.charger(locataire, new ListePrixId(ID))).isEmpty();
    }

    @Test
    void doitRefuserLeChargementAUnChefDeSite() {
        // Arrange
        ChargerListePrixGestionnaire gestionnaire = gestionnaire(PorteeTarificationFixe.desSites(Set.of(new SiteId(UUID.randomUUID()))),
                contenu -> List.of(saisie(1, "DN-1", "4")));
        ChargerListePrixCommande commande = commande(Optional.of(TarificationFabrique.AUJOURDHUI));

        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    private ChargerListePrixGestionnaire gestionnaire(LigneSaisie... lignes) {
        return gestionnaire(ouvert(), contenu -> List.of(lignes));
    }

    private ChargerListePrixGestionnaire gestionnaire(PorteeTarification portee, FichiersListePrix fichiers) {
        return new ChargerListePrixGestionnaire(portee,
                new ChargerListePrixGestionnaire.Sources(fichiers, new ReferencesTarificationFixes(), catalogue, catalogue),
                new ChargerListePrixGestionnaire.Ecriture(listes, parametres, () -> ID, new HorlogeReglable(TarificationFabrique.INSTANT)),
                serialisation);
    }

    private static PorteeTarification ouvert() {
        return PorteeTarificationFixe.ouverteA(PermissionTarification.CHARGER);
    }

    private ChargerListePrixCommande commande(Optional<LocalDate> enVigueurLe) {
        return new ChargerListePrixCommande(locataire, new ChargerListePrixCommande.Saisie(
                Optional.of(CatalogueTarificationFixe.FOURNISSEUR.valeur()), enVigueurLe, CONTENU), TarificationFabrique.AUTEUR);
    }

    private static LigneSaisie saisie(int numero, String code, String prix) {
        return new LigneSaisie(numero, code, prix, Optional.empty());
    }
}
