package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.critere.CriteresAvis;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EchangeLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisResumeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EchangeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EnvoiBonVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.AvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.AvisLivraisonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EchangeRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiBonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Echange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ResultatEchange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEchange;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Contrat de la boîte d'envoi, des avis de livraison et du journal (VF-28), exécuté contre la doublure et contre PostgreSQL (LSP) :
 * un bon par commande, réservation des envois dus, un avis par numéro et fournisseur, lectures paginées et filtrées par tenant.
 */
public interface EchangesRepositoryContrat {

    EnvoiBonRepository envois();

    AvisLivraisonRepository avis();

    EchangeRepository journal();

    EchangeLecture lectureEchanges();

    private static Pagination premiere() {
        return new Pagination(1, 20);
    }

    @Test
    default void doitProgrammerUnSeulEnvoiParCommande() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        UUID commande = UUID.randomUUID();
        FournisseurId fournisseur = EchangesFabrique.fournisseur();
        boolean premier = envois().programmer(EchangesFabrique.envoi(locataire, fournisseur, commande));

        // Act
        boolean second = envois().programmer(EchangesFabrique.envoi(locataire, fournisseur, commande));

        // Assert
        assertThat(List.of(premier, second, lectureEchanges().envois(locataire, Optional.empty(), premiere()).total())).containsExactly(true, false, 1L);
    }

    @Test
    default void doitProgrammerUnEnvoiParAvenantDUneMemeCommande() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        UUID commande = UUID.randomUUID();
        FournisseurId fournisseur = EchangesFabrique.fournisseur();
        boolean origine = envois().programmer(EchangesFabrique.envoi(locataire, fournisseur, commande, 0));
        boolean avenant = envois().programmer(EchangesFabrique.envoi(locataire, fournisseur, commande, 1));

        // Act
        boolean rejoue = envois().programmer(EchangesFabrique.envoi(locataire, fournisseur, commande, 1));

        // Assert
        assertThat(List.of(origine, avenant, rejoue)).containsExactly(true, true, false);
        assertThat(lectureEchanges().envois(locataire, Optional.empty(), premiere()).total()).isEqualTo(2L);
    }

    @Test
    default void doitChargerLEnvoiDUnBonParCommandeEtAvenant() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        UUID commande = UUID.randomUUID();
        EnvoiBon avenant = EchangesFabrique.envoi(locataire, EchangesFabrique.fournisseur(), commande, 2);
        envois().programmer(avenant);

        // Act
        Optional<EnvoiBon> relu = envois().charger(locataire, new ReferenceBon(commande, 2));

        // Assert
        assertThat(relu).contains(avenant);
        assertThat(envois().charger(locataire, new ReferenceBon(commande, 1))).isEmpty();
        assertThat(envois().charger(EchangesFabrique.locataire(), new ReferenceBon(commande, 2))).isEmpty();
    }

    @Test
    default void doitEnregistrerLeRetraitDUnEnvoi() {
        // Arrange
        EnvoiBon envoi = EchangesFabrique.envoi(EchangesFabrique.locataire(), EchangesFabrique.fournisseur(), UUID.randomUUID());
        envois().programmer(envoi);
        EnvoiBon retire = envoi.retirer().orElseThrow();

        // Act
        envois().enregistrer(retire);

        // Assert
        assertThat(envois().charger(envoi.locataire(), envoi.id())).contains(retire);
        assertThat(envois().reserver(envoi.locataire(), EchangesFabrique.LE.plusSeconds(3600), Duration.ofMinutes(5), 10)).isEmpty();
    }

    @Test
    default void doitRelireUnEnvoiIdentique() {
        // Arrange
        EnvoiBon envoi = EchangesFabrique.envoi(EchangesFabrique.locataire(), EchangesFabrique.fournisseur(), UUID.randomUUID());
        envois().programmer(envoi);

        // Act
        Optional<EnvoiBon> relu = envois().charger(envoi.locataire(), envoi.id());

        // Assert
        assertThat(relu).contains(envoi);
    }

    @Test
    default void doitTaireLEnvoiDUnAutreTenant() {
        // Arrange
        EnvoiBon envoi = EchangesFabrique.envoi(EchangesFabrique.locataire(), EchangesFabrique.fournisseur(), UUID.randomUUID());
        envois().programmer(envoi);

        // Act
        Optional<EnvoiBon> relu = envois().charger(EchangesFabrique.locataire(), envoi.id());

        // Assert
        assertThat(relu).isEmpty();
    }

    @Test
    default void doitEnregistrerLeSuiviDUnEnvoi() {
        // Arrange
        EnvoiBon envoi = EchangesFabrique.envoi(EchangesFabrique.locataire(), EchangesFabrique.fournisseur(), UUID.randomUUID());
        envois().programmer(envoi);
        EnvoiBon echoue = envoi.echouer("integration.echanges.reseau", EchangesFabrique.LE, PolitiqueResilience.PAR_DEFAUT);

        // Act
        envois().enregistrer(echoue);

        // Assert
        assertThat(envois().charger(envoi.locataire(), envoi.id())).contains(echoue);
    }

    @Test
    default void doitReserverUneFoisLesEnvoisDus() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        EnvoiBon du = EchangesFabrique.envoi(locataire, EchangesFabrique.fournisseur(), UUID.randomUUID());
        EnvoiBon envoye = EchangesFabrique.envoi(locataire, EchangesFabrique.fournisseur(), UUID.randomUUID());
        envois().programmer(du);
        envois().programmer(envoye);
        envois().enregistrer(envoye.reussir(EchangesFabrique.LE));
        List<EnvoiBon> reserves = envois().reserver(locataire, EchangesFabrique.LE, Duration.ofMinutes(5), 10);

        // Act
        List<EnvoiBon> seconde = envois().reserver(locataire, EchangesFabrique.LE.plusSeconds(60), Duration.ofMinutes(5), 10);

        // Assert
        assertThat(List.of(reserves, seconde)).containsExactly(List.of(du.differer(EchangesFabrique.LE.plus(Duration.ofMinutes(5)))),
                List.of());
    }

    @Test
    default void doitListerLesEnvoisFiltresParEtat() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        EnvoiBon attente = EchangesFabrique.envoi(locataire, EchangesFabrique.fournisseur(), UUID.randomUUID());
        EnvoiBon envoye = EchangesFabrique.envoi(locataire, EchangesFabrique.fournisseur(), UUID.randomUUID());
        envois().programmer(attente);
        envois().programmer(envoye);
        envois().enregistrer(envoye.reussir(EchangesFabrique.LE.plusSeconds(1)));

        // Act
        Page<EnvoiBonVue> envoyes = lectureEchanges().envois(locataire, Optional.of(EtatEnvoi.ENVOYE), premiere());

        // Assert
        assertThat(envoyes.elements()).singleElement().satisfies(vue -> assertThat(List.of(vue.id(), vue.suivi().etat(),
                vue.suivi().envoyeLe(), vue.numeroCommande())).containsExactly(envoye.id().valeur(), "ENVOYE",
                Optional.of(EchangesFabrique.LE.plusSeconds(1)), EchangesFabrique.NUMERO_COMMANDE));
    }

    @Test
    default void doitAjouterUnSeulAvisParNumeroEtFournisseur() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        FournisseurId fournisseur = EchangesFabrique.fournisseur();
        ContenuAvis contenu = EchangesFabrique.contenu("ASN-1", EchangesFabrique.ligne("DN-1", "2.5"));
        boolean premier = avis().ajouter(EchangesFabrique.avis(locataire, fournisseur, UUID.randomUUID(), contenu));

        // Act
        boolean second = avis().ajouter(EchangesFabrique.avis(locataire, fournisseur, UUID.randomUUID(), contenu));

        // Assert
        assertThat(List.of(premier, second, avis().ajouter(EchangesFabrique.avis(locataire, EchangesFabrique.fournisseur(),
                UUID.randomUUID(), contenu)))).containsExactly(true, false, true);
    }

    @Test
    default void doitRelireUnAvisIdentiqueParIdentifiantEtParNumero() {
        // Arrange
        AvisLivraison recu = EchangesFabrique.avis(EchangesFabrique.locataire(), EchangesFabrique.fournisseur(), UUID.randomUUID(),
                EchangesFabrique.contenu("ASN-2", EchangesFabrique.ligne("DN-1", "2.500"), EchangesFabrique.substitut("DN-9", "1", "DN-2")));
        avis().ajouter(recu);

        // Act
        Optional<AvisLivraison> relu = avis().charger(recu.locataire(), recu.id());

        // Assert
        assertThat(List.of(relu, avis().parNumero(recu.locataire(), recu.rattachement().fournisseur(), new NumeroAvis("ASN-2"))))
                .allSatisfy(lu -> assertThat(lu).get().usingRecursiveComparison().withComparatorForType(BigDecimal::compareTo,
                        BigDecimal.class).isEqualTo(recu));
    }

    @Test
    default void doitRelireLeLotEtLaPeremptionAnnonces() {
        // Arrange
        AvisLivraison recu = EchangesFabrique.avis(EchangesFabrique.locataire(), EchangesFabrique.fournisseur(), UUID.randomUUID(),
                EchangesFabrique.contenu("ASN-5", EchangesFabrique.tracee("DN-1", "3", "L-2026/12.A", LocalDate.of(2027, 1, 15)),
                        EchangesFabrique.ligne("DN-2", "1")));
        avis().ajouter(recu);

        // Act
        Optional<AvisLivraison> relu = avis().charger(recu.locataire(), recu.id());

        // Assert
        assertThat(relu).get().usingRecursiveComparison().withComparatorForType(BigDecimal::compareTo, BigDecimal.class).isEqualTo(recu);
    }

    @Test
    default void doitRendreLAvisLePlusRecentDUneCommande() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        UUID commande = UUID.randomUUID();
        Instant midi = Instant.parse("2026-12-03T17:00:00Z");
        AvisLivraison ancien = EchangesFabrique.avisDeCommande(locataire, commande, EchangesFabrique.contenu("ASN-6",
                EchangesFabrique.ligne("DN-1", "1")), midi.minusSeconds(3600));
        AvisLivraison recent = EchangesFabrique.avisDeCommande(locataire, commande, EchangesFabrique.contenu("ASN-7",
                EchangesFabrique.ligne("DN-1", "2")), midi);
        avis().ajouter(recent);
        avis().ajouter(ancien);
        avis().ajouter(EchangesFabrique.avisDeCommande(locataire, UUID.randomUUID(), EchangesFabrique.contenu("ASN-8",
                EchangesFabrique.ligne("DN-1", "3")), midi.plusSeconds(60)));

        // Act
        Optional<AvisLivraison> dernier = avis().dernierPourCommande(locataire, new CommandeRattachee(commande));

        // Assert
        assertThat(dernier.map(AvisLivraison::id)).contains(recent.id());
    }

    @Test
    default void doitNeRendreAucunAvisPourUneCommandeSansAvisOuDUnAutreTenant() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        UUID commande = UUID.randomUUID();
        avis().ajouter(EchangesFabrique.avisDeCommande(locataire, commande, EchangesFabrique.contenu("ASN-9",
                EchangesFabrique.ligne("DN-1", "1")), Instant.parse("2026-12-03T17:00:00Z")));

        // Act
        List<Optional<AvisLivraison>> lus = List.of(avis().dernierPourCommande(EchangesFabrique.locataire(), new CommandeRattachee(commande)),
                avis().dernierPourCommande(locataire, new CommandeRattachee(UUID.randomUUID())));

        // Assert
        assertThat(lus).containsOnly(Optional.empty());
    }

    @Test
    default void doitRelireUnAvisSansLivraisonPrevue() {
        // Arrange
        AvisLivraison recu = EchangesFabrique.avis(EchangesFabrique.locataire(), EchangesFabrique.fournisseur(), UUID.randomUUID(),
                new ContenuAvis(new NumeroAvis("ASN-3"), EchangesFabrique.NUMERO_COMMANDE, Optional.empty(),
                        List.<LigneAvis>of(EchangesFabrique.ligne("DN-1", "1"))));
        avis().ajouter(recu);

        // Act
        Optional<AvisLivraison> relu = avis().charger(recu.locataire(), recu.id());

        // Assert
        assertThat(relu).get().extracting(lu -> lu.contenu().livraisonPrevue()).isEqualTo(Optional.empty());
    }

    @Test
    default void doitTaireLAvisDUnAutreTenant() {
        // Arrange
        AvisLivraison recu = EchangesFabrique.avis(EchangesFabrique.locataire(), EchangesFabrique.fournisseur(), UUID.randomUUID(),
                EchangesFabrique.contenu("ASN-4", EchangesFabrique.ligne("DN-1", "1")));
        avis().ajouter(recu);

        // Act
        Optional<AvisLivraison> relu = avis().charger(EchangesFabrique.locataire(), recu.id());

        // Assert
        assertThat(relu).isEmpty();
    }

    @Test
    default void doitListerLesAvisFiltresParCommandeEtParSites() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        UUID site = UUID.randomUUID();
        AvisLivraison visible = EchangesFabrique.avis(locataire, EchangesFabrique.fournisseur(), site,
                EchangesFabrique.contenu("ASN-5", EchangesFabrique.ligne("DN-1", "1")));
        avis().ajouter(visible);
        avis().ajouter(EchangesFabrique.avis(locataire, EchangesFabrique.fournisseur(), UUID.randomUUID(),
                EchangesFabrique.contenu("ASN-6", EchangesFabrique.ligne("DN-1", "1"))));

        // Act
        Page<AvisResumeVue> page = lectureEchanges().avis(locataire, new CriteresAvis(Optional.of(EchangesFabrique.NUMERO_COMMANDE),
                Optional.of(Set.of(site))), premiere());

        // Assert
        assertThat(page.elements()).singleElement().satisfies(vue -> assertThat(List.of(vue.id(), vue.numero(), vue.lignes(),
                vue.commande().site())).containsExactly(visible.id().valeur(), "ASN-5", 1, site));
    }

    @Test
    default void doitNeRienListerPourUnePorteeSansSite() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        avis().ajouter(EchangesFabrique.avis(locataire, EchangesFabrique.fournisseur(), UUID.randomUUID(),
                EchangesFabrique.contenu("ASN-7", EchangesFabrique.ligne("DN-1", "1"))));

        // Act
        Page<AvisResumeVue> page = lectureEchanges().avis(locataire, new CriteresAvis(Optional.empty(), Optional.of(Set.of())), premiere());

        // Assert
        assertThat(List.of(page.elements(), page.total())).containsExactly(List.of(), 0L);
    }

    @Test
    default void doitListerTousLesAvisDuTenantSansCritere() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        avis().ajouter(EchangesFabrique.avis(locataire, EchangesFabrique.fournisseur(), UUID.randomUUID(),
                EchangesFabrique.contenu("ASN-8", EchangesFabrique.ligne("DN-1", "1"))));

        // Act
        Page<AvisResumeVue> page = lectureEchanges().avis(locataire, new CriteresAvis(Optional.empty(), Optional.empty()), premiere());

        // Assert
        assertThat(page.total()).isEqualTo(1L);
    }

    @Test
    default void doitJournaliserUnResumeEtLeListerDuPlusRecentAuPlusAncien() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        FournisseurId fournisseur = EchangesFabrique.fournisseur();
        journal().consigner(locataire, echange(locataire, fournisseur, 0, Optional.empty()));
        journal().consigner(locataire, echange(locataire, fournisseur, 60, Optional.of("C-2026-0042")));
        journal().consigner(locataire, echange(locataire, EchangesFabrique.fournisseur(), 30, Optional.empty()));

        // Act
        Page<EchangeVue> page = lectureEchanges().echanges(locataire, Optional.of(fournisseur), premiere());

        // Assert
        assertThat(page.elements()).extracting(EchangeVue::reference, EchangeVue::le, EchangeVue::code)
                .containsExactly(tuple(Optional.of("C-2026-0042"), EchangesFabrique.LE.plusSeconds(60),
                        Optional.of("integration.echanges.reseau")), tuple(Optional.empty(), EchangesFabrique.LE,
                        Optional.of("integration.echanges.reseau")));
    }

    @Test
    default void doitListerToutLeJournalDuTenantSansFiltre() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        journal().consigner(locataire, echange(locataire, EchangesFabrique.fournisseur(), 0, Optional.empty()));
        journal().consigner(locataire, echange(locataire, EchangesFabrique.fournisseur(), 1, Optional.empty()));

        // Act
        Page<EchangeVue> page = lectureEchanges().echanges(locataire, Optional.empty(), premiere());

        // Assert
        assertThat(List.of(page.total(), lectureEchanges().echanges(EchangesFabrique.locataire(), Optional.empty(), premiere()).total()))
                .containsExactly(2L, 0L);
    }

    private static Echange echange(LocataireId locataire, FournisseurId fournisseur, long secondes, Optional<String> reference) {
        return new Echange(locataire, fournisseur, new Echange.Nature(TypeEchange.BON, ResultatEchange.ECHEC,
                EchangesFabrique.LE.plusSeconds(secondes), Duration.ofMillis(12)), new Echange.Resume(1, 0,
                Optional.of("integration.echanges.reseau"), reference));
    }
}
