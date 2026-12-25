package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.critere.CriteresCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.AvenantRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Avenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AvenantId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CanalEnvoi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DemandeAvenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifAnnulation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifAvenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OrigineConfirmation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteCommandee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.StatutCommandeFournisseur;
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
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat du cycle de vie des commandes (VF-92, ADR 0206), exécuté contre la doublure et contre PostgreSQL (LSP) : confirmation,
 * annulation et échecs d'envoi relus ; avenant inscrit en ajout seul (numéro unique par commande), historique du plus récent au plus
 * ancien ; filtre par statut identique à la dérivation ; fournisseur rattaché qui lit encore sa commande annulée après l'envoi.
 */
public interface CycleCommandeContrat {

    Instant PLUS_TARD = Instant.parse("2026-12-06T09:00:00Z");
    Acteur VALIDEUR = new Acteur("valideur-essai");
    Pagination PREMIERE_PAGE = new Pagination(1, 20);

    CommandeRepository commandes();

    CommandeLecture lecture();

    AvenantRepository avenants();

    CommandeFabrique fabrique();

    /** Commande envoyée et enregistrée (version 2). */
    default CommandeFournisseur envoyee(LocataireId locataire) {
        CommandeFournisseur commande = fabrique().commande(locataire);
        commandes().ajouter(commande);
        commande.soumettre(new Modification(VersionAgregat.INITIALE, CommandeFabrique.CHEF, PLUS_TARD));
        commandes().enregistrer(commande, VersionAgregat.INITIALE);
        commande.valider(new Modification(new VersionAgregat(1), CommandeFabrique.CONSEILLER, PLUS_TARD));
        commandes().enregistrer(commande, new VersionAgregat(1));
        return commande;
    }

    /** Applique l'action sur la version lue, puis enregistre. */
    default void enregistrer(CommandeFournisseur commande, Consumer<Modification> action) {
        VersionAgregat lue = commande.revision().version();
        action.accept(new Modification(lue, VALIDEUR, PLUS_TARD));
        commandes().enregistrer(commande, lue);
    }

    /** Avenant inscrit puis commande amendée enregistrée, dans cet ordre (le déclencheur relit le dernier avenant). */
    default Avenant amender(CommandeFournisseur commande, String quantitePoulet) {
        VersionAgregat lue = commande.revision().version();
        Avenant avenant = commande.amender(new DemandeAvenant(new AvenantId(UUID.randomUUID()), new MotifAvenant("Ajustement"),
                Map.of(CommandeFabrique.POULET, new QuantiteCommandee(new BigDecimal(quantitePoulet)))),
                new Modification(lue, VALIDEUR, PLUS_TARD), false);
        avenants().ajouter(commande, avenant);
        commandes().enregistrer(commande, lue);
        return avenant;
    }

    default Page<CommandeVue> statut(LocataireId locataire, StatutCommandeFournisseur statut) {
        CriteresCommandes.Filtres filtres = new CriteresCommandes.Filtres(Optional.empty(), Optional.empty(), Set.of(), Optional.of(statut));
        return lecture().commandes(locataire, new CriteresCommandes(filtres, Optional.empty(), Optional.empty()), PREMIERE_PAGE);
    }

    @Test
    default void doitRelireLaConfirmationEtLeStatut() {
        // Arrange
        CommandeFournisseur commande = envoyee(new LocataireId(UUID.randomUUID()));
        enregistrer(commande, modification -> commande.confirmer(OrigineConfirmation.INTERNE, modification));

        // Act
        CommandeDetailVue detail = lecture().commande(commande.locataire(), commande.id()).orElseThrow();

        // Assert
        assertThat(commandes().charger(commande.locataire(), commande.id()).orElseThrow().cycle()).isEqualTo(commande.cycle());
        assertThat(detail.cycle().confirmation()).hasValueSatisfying(confirmation -> {
            assertThat(confirmation.origine()).isEqualTo("INTERNE");
            assertThat(confirmation.acte()).isEqualTo(new CommandeDetailVue.Acte(VALIDEUR.sujet(), PLUS_TARD));
        });
        assertThat(detail.commande().bilan().statut()).isEqualTo("CONFIRMEE");
    }

    @Test
    default void doitRelireLAnnulationEtLaMontrerAuFournisseurRattache() {
        // Arrange
        CommandeFournisseur commande = envoyee(new LocataireId(UUID.randomUUID()));
        enregistrer(commande, modification -> commande.annuler(new MotifAnnulation("Site fermé"), modification, false));
        CommandeFournisseur brouillonAnnule = fabrique().commande(commande.locataire(), commande.entete().site(),
                commande.entete().fournisseur(), PLUS_TARD);
        commandes().ajouter(brouillonAnnule);
        enregistrer(brouillonAnnule, modification -> brouillonAnnule.annuler(new MotifAnnulation("Doublon"), modification, false));

        // Act
        Page<CommandeVue> rattache = lecture().commandes(commande.locataire(), new CriteresCommandes(CriteresCommandes.Filtres.AUCUN,
                Optional.of(Set.of()), Optional.of(commande.entete().fournisseur())), PREMIERE_PAGE);

        // Assert
        assertThat(rattache.elements()).extracting(CommandeVue::id).containsExactly(commande.id().valeur());
        assertThat(rattache.elements().getFirst().bilan().statut()).isEqualTo("ANNULEE");
        assertThat(lecture().commande(commande.locataire(), commande.id()).orElseThrow().cycle().annulation())
                .hasValueSatisfying(annulation -> assertThat(annulation.motif()).isEqualTo("Site fermé"));
        assertThat(commandes().charger(commande.locataire(), commande.id()).orElseThrow().cycle()).isEqualTo(commande.cycle());
    }

    @Test
    default void doitRelireLesEchecsDEnvoiParCanalEtFiltrerParStatut() {
        // Arrange
        CommandeFournisseur enEchec = envoyee(new LocataireId(UUID.randomUUID()));
        enregistrer(enEchec, modification -> enEchec.consignerEchec(CanalEnvoi.API, modification));
        enregistrer(enEchec, modification -> enEchec.consignerEchec(CanalEnvoi.COURRIEL, modification));
        CommandeFournisseur envoyee = envoyee(enEchec.locataire());

        // Act
        Page<CommandeVue> echecs = statut(enEchec.locataire(), StatutCommandeFournisseur.ENVOI_EN_ECHEC);

        // Assert
        assertThat(echecs.elements()).extracting(CommandeVue::id).containsExactly(enEchec.id().valeur());
        assertThat(statut(enEchec.locataire(), StatutCommandeFournisseur.ENVOYEE).elements()).extracting(CommandeVue::id)
                .containsExactly(envoyee.id().valeur());
        assertThat(lecture().commande(enEchec.locataire(), enEchec.id()).orElseThrow().cycle().echecs())
                .extracting(CommandeDetailVue.EchecEnvoi::canal).containsExactly("COURRIEL", "API");
        assertThat(commandes().charger(enEchec.locataire(), enEchec.id()).orElseThrow().cycle()).isEqualTo(enEchec.cycle());
    }

    @Test
    default void doitFiltrerChaqueStatutSansReceptionCommeLaDerivation() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CommandeFournisseur brouillon = fabrique().commande(locataire);
        commandes().ajouter(brouillon);
        CommandeFournisseur confirmee = envoyee(locataire);
        enregistrer(confirmee, modification -> confirmee.confirmer(OrigineConfirmation.INTERNE, modification));

        // Act
        Page<CommandeVue> confirmees = statut(locataire, StatutCommandeFournisseur.CONFIRMEE);

        // Assert
        assertThat(confirmees.elements()).extracting(CommandeVue::id).containsExactly(confirmee.id().valeur());
        assertThat(statut(locataire, StatutCommandeFournisseur.BROUILLON).elements()).extracting(CommandeVue::id)
                .containsExactly(brouillon.id().valeur());
        assertThat(statut(locataire, StatutCommandeFournisseur.A_VALIDER).total()).isZero();
        assertThat(statut(locataire, StatutCommandeFournisseur.RECUE).total()).isZero();
        assertThat(statut(locataire, StatutCommandeFournisseur.RECUE_PARTIELLEMENT).total()).isZero();
        assertThat(statut(locataire, StatutCommandeFournisseur.ANNULEE).total()).isZero();
    }

    @Test
    default void doitInscrireLAvenantEtRelireLHistoriqueDuPlusRecent() {
        // Arrange
        CommandeFournisseur commande = envoyee(new LocataireId(UUID.randomUUID()));
        amender(commande, "4");

        // Act
        amender(commande, "2");

        // Assert
        CommandeDetailVue detail = lecture().commande(commande.locataire(), commande.id()).orElseThrow();
        assertThat(detail.cycle().avenant()).isEqualTo(2);
        assertThat(detail.cycle().avenants()).extracting(CommandeDetailVue.AvenantVue::numero).containsExactly(2, 1);
        CommandeDetailVue.Changement dernier = detail.cycle().avenants().getFirst().lignes().getFirst();
        assertThat(dernier.denree()).isEqualTo("Poitrine de poulet");
        assertThat(dernier.avant()).isEqualByComparingTo("4");
        assertThat(dernier.apres()).isEqualByComparingTo("2");
        assertThat(detail.lignes()).filteredOn(ligne -> ligne.denree().id().equals(CommandeFabrique.POULET.valeur())).singleElement()
                .satisfies(ligne -> assertThat(ligne.commandee().quantite()).isEqualByComparingTo("2"));
        assertThat(commandes().charger(commande.locataire(), commande.id()).orElseThrow().cycle().avenant()).isEqualTo(2);
    }

    @Test
    default void doitRefuserUnNumeroDAvenantDejaPris() {
        // Arrange
        CommandeFournisseur commande = envoyee(new LocataireId(UUID.randomUUID()));
        Avenant premier = amender(commande, "4");
        Avenant doublon = new Avenant(new AvenantId(UUID.randomUUID()), premier.numero(), premier.motif(), premier.acte(),
                premier.changements());

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> avenants().ajouter(commande, doublon));
    }
}
