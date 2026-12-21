package ca.vinaitsolution.vinafoodservice.integration.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.AppliquerLotCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ValiderLotCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.AppliquerLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ValiderLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.port.RenduReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.port.UniteDeTravailReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ExporterRapportLotRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireGabaritRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireLotRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerLignesLotRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerLotsRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerTypesRepriseRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ExporterRapportLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireGabaritGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerLignesLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerLotsGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerTypesRepriseGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.service.CiblesReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ColonneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FichierRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.GabaritRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LotRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.RapportLotVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.LotReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.LotRepriseIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.RepriseHorsPortee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatLot;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.StatutLigneReprise;
import ca.vinaitsolution.vinafoodservice.integration.doublure.CibleEssai;
import ca.vinaitsolution.vinafoodservice.integration.doublure.RepriseFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ReprisesMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Cas d'utilisation de la reprise des données (VF-29, EF-59) : dépôt validé sans rien écrire, application en une transaction,
 * rejeu sans doublon, version lue, portée sur tout le tenant, rapports et gabarits.
 */
class RepriseGestionnairesTest {

    private static final byte[] FICHIER = "code;nom\nA;Alpha\nB;\n".getBytes(StandardCharsets.UTF_8);
    private static final LocalDate OUVERTURE = LocalDate.of(2026, 11, 28);
    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000029");

    private final LocataireId locataire = RepriseFabrique.locataire();
    private final ReprisesMemoire lots = new ReprisesMemoire();
    private final CibleEssai cible = new CibleEssai();
    private final CibleEssai datee = new CibleEssai("ouverture", CibleEssai.RANG_DATE);
    private final CiblesReprise cibles = new CiblesReprise(List.of(new CibleEssai("prix", 2), cible, datee));
    private final PorteeReprise toutLeTenant = new PorteeReprise(permission -> Optional.empty());
    private final PorteeReprise unSite = new PorteeReprise(permission -> Optional.of(Set.of(UUID.randomUUID())));
    private final Transaction transaction = new Transaction();
    private final HorlogeReglable horloge = new HorlogeReglable(RepriseFabrique.INSTANT);
    private final ValiderLotGestionnaire validation = new ValiderLotGestionnaire(cibles, toutLeTenant,
            new ValiderLotGestionnaire.Outils(lots, () -> ID, horloge, transaction));
    private final AppliquerLotGestionnaire application = new AppliquerLotGestionnaire(cibles, toutLeTenant,
            new AppliquerLotGestionnaire.Services(lots, transaction, horloge));
    private final Rendu rendu = new Rendu();

    @Test
    void doitValiderUnLotLigneParLigneSansRienEcrireDansLeModuleCible() {
        // Act
        LotRepriseId id = validation.traiter(depot(Optional.of(CibleEssai.TYPE), FICHIER));

        // Assert
        LotReprise lot = lots.verrouiller(locataire, id).orElseThrow();
        assertThat(lot.identite().numero()).isEqualTo(1);
        assertThat(lot.etat()).isEqualTo(EtatLot.VALIDE_AVEC_ERREURS);
        assertThat(lot.depot().le()).isEqualTo(RepriseFabrique.INSTANT);
        assertThat(lot.verdicts()).extracting(verdict -> verdict.statut()).containsExactly(StatutLigneReprise.A_APPLIQUER,
                StatutLigneReprise.REJETEE);
        assertThat(cible.journal()).isEmpty();
    }

    @Test
    void doitTirerLeNumeroEtAjouterLeLotDansUneSeuleTransaction() {
        // Act
        validation.traiter(depot(Optional.of(CibleEssai.TYPE), FICHIER));

        // Assert
        assertThat(transaction.executions).isEqualTo(1);
    }

    @Test
    void doitConserverLaDateDOuvertureEtLaRendreALaCibleAChaqueApplication() {
        // Arrange
        LotRepriseId id = validation.traiter(depotDate("ouverture"));

        // Act
        application.traiter(new AppliquerLotCommande(locataire, id, VersionAgregat.INITIALE, RepriseFabrique.AUTEUR));

        // Assert
        assertThat(lots.verrouiller(locataire, id).orElseThrow().contenu().dateOuverture()).contains(OUVERTURE);
        assertThat(datee.journal()).containsExactly("A ouvert le 2026-11-28 par " + RepriseFabrique.AUTEUR.sujet());
    }

    @Test
    void doitRefuserUneDateDOuvertureAUnTypeQuiNeSeDatePas() {
        // Act
        Throwable refus = catchThrowable(() -> validation.traiter(depotDate(CibleEssai.TYPE)));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ValidationEchouee.class, echec -> assertThat(echec.erreurs()).containsExactly(
                new ErreurChamp("dateOuverture", "integration.reprise.date-ouverture.sans-objet")));
        assertThat(transaction.executions).isZero();
    }

    @Test
    void doitRefuserUnTypeInconnuSansJugerSaDateDOuverture() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> validation.traiter(depotDate("meteo")))
                .satisfies(refus -> assertThat(refus.erreurs()).extracting(ErreurChamp::champ).containsExactly("type"));
    }

    @Test
    void doitRefuserUnFichierHorsGabaritSansOuvrirDeTransaction() {
        // Arrange
        byte[] autre = "code_produit;prix\nA;1\n".getBytes(StandardCharsets.UTF_8);

        // Act
        Throwable refus = catchThrowable(() -> validation.traiter(depot(Optional.of(CibleEssai.TYPE), autre)));

        // Assert
        assertThat(refus).isInstanceOf(ValidationEchouee.class);
        assertThat(transaction.executions).isZero();
    }

    @Test
    void doitRefuserUnDepotSansType() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> validation.traiter(depot(Optional.empty(), FICHIER)))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("type", "integration.reprise.type-inconnu"));
    }

    @Test
    void doitRefuserUnTypeQueNulModuleNeReprend() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> validation.traiter(depot(Optional.of("recettes"), FICHIER)))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("type", "integration.reprise.type-inconnu"));
    }

    @Test
    void doitRefuserEntierUnFichierQuiNeSuitPasLeGabarit() {
        // Arrange
        byte[] autre = "code_produit;prix\nA;1\n".getBytes(StandardCharsets.UTF_8);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> validation.traiter(depot(Optional.of(CibleEssai.TYPE), autre)))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fichier", "integration.fichier.entete"));
    }

    @Test
    void doitRefuserLaRepriseAQuiNeLaDetientQueSurCertainsSites() {
        // Arrange
        ValiderLotGestionnaire limite = new ValiderLotGestionnaire(cibles, unSite,
                new ValiderLotGestionnaire.Outils(lots, () -> ID, horloge, transaction));

        // Act & Assert
        assertThatExceptionOfType(RepriseHorsPortee.class).isThrownBy(() -> limite.traiter(depot(Optional.of(CibleEssai.TYPE), FICHIER)));
    }

    @Test
    void doitAppliquerUnLotEnUneTransactionAvecSonOptionEtSonAuteur() {
        // Arrange
        LotRepriseId id = validation.traiter(new ValiderLotCommande(locataire, new ValiderLotCommande.Depot(Optional.of(CibleEssai.TYPE),
                true, Optional.empty(), FICHIER), RepriseFabrique.AUTEUR));
        int avantApplication = transaction.executions;

        // Act
        application.traiter(new AppliquerLotCommande(locataire, id, VersionAgregat.INITIALE, RepriseFabrique.AUTEUR));

        // Assert
        LotReprise lot = lots.verrouiller(locataire, id).orElseThrow();
        assertThat(lot.etat()).isEqualTo(EtatLot.APPLIQUE);
        assertThat(lot.nombre(StatutLigneReprise.APPLIQUEE)).isEqualTo(1);
        assertThat(cible.journal()).containsExactly("A active par " + RepriseFabrique.AUTEUR.sujet());
        assertThat(transaction.executions - avantApplication).isEqualTo(1);
    }

    @Test
    void doitRejouerUnLotSansRienDupliquer() {
        // Arrange
        LotRepriseId id = validation.traiter(depot(Optional.of(CibleEssai.TYPE), FICHIER));
        application.traiter(new AppliquerLotCommande(locataire, id, VersionAgregat.INITIALE, RepriseFabrique.AUTEUR));

        // Act
        application.traiter(new AppliquerLotCommande(locataire, id, VersionAgregat.INITIALE.suivante(), RepriseFabrique.AUTEUR));

        // Assert
        LotReprise lot = lots.verrouiller(locataire, id).orElseThrow();
        assertThat(lot.suivi().applications()).isEqualTo(2);
        assertThat(lot.nombre(StatutLigneReprise.INCHANGEE)).isEqualTo(1);
        assertThat(cible.journal()).hasSize(1);
    }

    @Test
    void doitRefuserUneApplicationSurUneVersionDepasseeEnNommantLAuteur() {
        // Arrange
        LotRepriseId id = validation.traiter(depot(Optional.of(CibleEssai.TYPE), FICHIER));
        AppliquerLotCommande depassee = new AppliquerLotCommande(locataire, id, VersionAgregat.INITIALE.suivante(), RepriseFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> application.traiter(depassee))
                .satisfies(conflit -> assertThat(conflit.sujetAuteur()).contains(RepriseFabrique.AUTEUR.sujet()));
    }

    @Test
    void doitNommerLAuteurDeLaDerniereApplicationQuandLaVersionEstDepassee() {
        // Arrange
        LotRepriseId id = validation.traiter(depot(Optional.of(CibleEssai.TYPE), FICHIER));
        application.traiter(new AppliquerLotCommande(locataire, id, VersionAgregat.INITIALE, RepriseFabrique.AUTEUR));
        horloge.avancer(Duration.ofMinutes(5));
        AppliquerLotCommande depassee = new AppliquerLotCommande(locataire, id, VersionAgregat.INITIALE, RepriseFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> application.traiter(depassee))
                .satisfies(conflit -> assertThat(conflit.modifieLe()).isEqualTo(RepriseFabrique.INSTANT));
    }

    @Test
    void doitRendreIntrouvableLeLotDUnAutreTenant() {
        // Arrange
        LotRepriseId id = validation.traiter(depot(Optional.of(CibleEssai.TYPE), FICHIER));
        AppliquerLotCommande autreTenant = new AppliquerLotCommande(RepriseFabrique.locataire(), id, VersionAgregat.INITIALE,
                RepriseFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(LotRepriseIntrouvable.class).isThrownBy(() -> application.traiter(autreTenant));
    }

    @Test
    void doitRefuserLApplicationHorsDeLaPorteeDuTenant() {
        // Arrange
        AppliquerLotGestionnaire limite = new AppliquerLotGestionnaire(cibles, unSite, new AppliquerLotGestionnaire.Services(lots,
                transaction, horloge));
        AppliquerLotCommande commande = new AppliquerLotCommande(locataire, new LotRepriseId(ID), VersionAgregat.INITIALE,
                RepriseFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(RepriseHorsPortee.class).isThrownBy(() -> limite.traiter(commande));
    }

    @Test
    void doitListerLesTypesDansLeurRang() {
        // Act
        List<GabaritRepriseVue> types = new ListerTypesRepriseGestionnaire(cibles, toutLeTenant).traiter(new ListerTypesRepriseRequete());

        // Assert
        assertThat(types).extracting(GabaritRepriseVue::type).containsExactly(CibleEssai.TYPE, "prix", "ouverture");
    }

    @Test
    void doitRendreLeGabaritDUnTypeDansLaLangueDemandee() {
        // Act
        Optional<FichierRepriseVue> gabarit = new LireGabaritGestionnaire(cibles, rendu, toutLeTenant)
                .traiter(new LireGabaritRequete("prix", "en-CA"));

        // Assert
        assertThat(gabarit).get().extracting(FichierRepriseVue::nomFichier).isEqualTo("prix-en-CA");
    }

    @Test
    void doitTaireLeGabaritDUnTypeInconnu() {
        // Act
        Optional<FichierRepriseVue> gabarit = new LireGabaritGestionnaire(cibles, rendu, toutLeTenant)
                .traiter(new LireGabaritRequete("inconnu", "fr-CA"));

        // Assert
        assertThat(gabarit).isEmpty();
    }

    @Test
    void doitListerLireEtDetaillerLesLotsDuTenant() {
        // Arrange
        LotRepriseId id = validation.traiter(depot(Optional.of(CibleEssai.TYPE), FICHIER));

        // Act
        Page<LotRepriseVue> page = new ListerLotsGestionnaire(lots, toutLeTenant).traiter(new ListerLotsRequete(locataire,
                new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).extracting(LotRepriseVue::id).containsExactly(id.valeur());
        assertThat(new LireLotGestionnaire(lots, toutLeTenant).traiter(new LireLotRequete(locataire, id))).isPresent();
        assertThat(new ListerLignesLotGestionnaire(lots, toutLeTenant).traiter(new ListerLignesLotRequete(locataire, id,
                Optional.of(StatutLigneReprise.REJETEE), new Pagination(1, 20))).elements()).extracting(LigneLotVue::numero)
                .containsExactly(3);
    }

    @Test
    void doitRendreIntrouvablesLesLignesDUnLotInconnu() {
        // Arrange
        ListerLignesLotRequete requete = new ListerLignesLotRequete(locataire, new LotRepriseId(ID), Optional.empty(),
                new Pagination(1, 20));
        ListerLignesLotGestionnaire lignes = new ListerLignesLotGestionnaire(lots, toutLeTenant);

        // Act & Assert
        assertThatExceptionOfType(LotRepriseIntrouvable.class).isThrownBy(() -> lignes.traiter(requete));
    }

    @Test
    void doitExporterLeRapportAvecLesColonnesDuGabarit() {
        // Arrange
        LotRepriseId id = validation.traiter(depot(Optional.of(CibleEssai.TYPE), FICHIER));

        // Act
        Optional<FichierRepriseVue> rapport = new ExporterRapportLotGestionnaire(lots, rendu, cibles, toutLeTenant)
                .traiter(new ExporterRapportLotRequete(locataire, id, "fr-CA"));

        // Assert
        assertThat(rapport).get().extracting(FichierRepriseVue::nomFichier).isEqualTo("rapport-1-2-colonnes");
    }

    @Test
    void doitExporterSansColonnesLeRapportDUnTypeQuePlusAucunModuleNePublie() {
        // Arrange
        LotRepriseId id = validation.traiter(depot(Optional.of(CibleEssai.TYPE), FICHIER));
        CiblesReprise sansEssai = new CiblesReprise(List.of(new CibleEssai("prix", 2)));

        // Act
        Optional<FichierRepriseVue> rapport = new ExporterRapportLotGestionnaire(lots, rendu, sansEssai, toutLeTenant)
                .traiter(new ExporterRapportLotRequete(locataire, id, "fr-CA"));

        // Assert
        assertThat(rapport).get().extracting(FichierRepriseVue::nomFichier).isEqualTo("rapport-1-0-colonnes");
    }

    @Test
    void doitRefuserChaqueLectureHorsDeLaPorteeDuTenant() {
        // Arrange
        LireLotGestionnaire lecture = new LireLotGestionnaire(lots, unSite);
        LireLotRequete requete = new LireLotRequete(locataire, new LotRepriseId(ID));

        // Act & Assert
        assertThatExceptionOfType(RepriseHorsPortee.class).isThrownBy(() -> lecture.traiter(requete));
    }

    private ValiderLotCommande depot(Optional<String> type, byte[] fichier) {
        return new ValiderLotCommande(locataire, new ValiderLotCommande.Depot(type, false, Optional.empty(), fichier),
                RepriseFabrique.AUTEUR);
    }

    private ValiderLotCommande depotDate(String type) {
        return new ValiderLotCommande(locataire, new ValiderLotCommande.Depot(Optional.of(type), false, Optional.of(OUVERTURE), FICHIER),
                RepriseFabrique.AUTEUR);
    }

    /** Transaction d'essai : compte ses exécutions. */
    private static final class Transaction implements UniteDeTravailReprise {

        private int executions;

        @Override
        public <T> T executer(Supplier<T> travail) {
            executions++;
            return travail.get();
        }
    }

    /** Rendu d'essai : le nom du fichier dit ce qui a été rendu. */
    private static final class Rendu implements RenduReprise {

        @Override
        public FichierRepriseVue gabarit(GabaritRepriseVue gabarit, String langue) {
            return new FichierRepriseVue(gabarit.type() + "-" + langue, "text/csv", new byte[0]);
        }

        @Override
        public FichierRepriseVue rapport(RapportLotVue rapport, List<ColonneRepriseVue> colonnes, String langue) {
            return new FichierRepriseVue("rapport-" + rapport.numero() + "-" + colonnes.size() + "-colonnes", "text/csv", new byte[0]);
        }
    }
}
