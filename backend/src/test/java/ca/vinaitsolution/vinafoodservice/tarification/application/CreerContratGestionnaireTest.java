package ca.vinaitsolution.vinafoodservice.tarification.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.CreerContratCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.CreerContratGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.Contrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.NumeroContratDejaUtilise;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.NumeroContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PeriodeContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.ContratRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.PorteeTarificationFixe;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Création d'un contrat d'approvisionnement sur doublures (VF-03, CA-9 ; EF-43) : références du tenant, erreurs ensemble, portée. */
class CreerContratGestionnaireTest {

    private static final UUID ID = UUID.randomUUID();
    private static final LocalDate DEBUT = LocalDate.of(2027, 1, 1);
    private static final LocalDate FIN = LocalDate.of(2027, 12, 31);
    private static final String PERIODE_INVALIDE = "tarification.contrat.periode-invalide";

    private final LocataireId locataire = TarificationFabrique.locataire();
    private final ContratRepositoryMemoire contrats = new ContratRepositoryMemoire();
    private final CreerContratGestionnaire creation = gestionnaire(PorteeTarificationFixe.ouverteA(PermissionTarification.ECRIRE));

    @Test
    void doitCreerUnContratALaVersionInitiale() {
        // Act
        ContratId id = creation.traiter(commande(" ca-2026-014 ", Optional.of(DEBUT), Optional.of(FIN), List.of(sites())));

        // Assert
        assertThat(contrats.charger(locataire, id)).get().isEqualTo(new Contrat(new Contrat.Entete(new ContratId(ID), locataire,
                CatalogueTarificationFixe.FOURNISSEUR, new Contrat.Conditions(new NumeroContrat("CA-2026-014"),
                new PeriodeContrat(DEBUT, FIN))), Set.of(new SiteId(ReferencesTarificationFixes.CAMP.id()),
                new SiteId(ReferencesTarificationFixes.CHANTIER.id())), List.of(),
                Revision.initiale(TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT)));
    }

    @Test
    void doitRendreToutesLesErreursEnsemble() {
        // Arrange
        CreerContratCommande commande = new CreerContratCommande(locataire, new CreerContratCommande.Saisie(Optional.empty(), "-",
                Optional.empty(), Optional.empty(), List.of(UUID.randomUUID())), TarificationFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class)).containsExactly(
                        new ErreurChamp("fournisseurId", "tarification.contrat.fournisseur-inconnu"),
                        new ErreurChamp("numero", "tarification.contrat.numero-invalide"),
                        new ErreurChamp("debut", PERIODE_INVALIDE), new ErreurChamp("fin", PERIODE_INVALIDE),
                        new ErreurChamp("siteIds", "tarification.contrat.site-inconnu"));
    }

    @Test
    void doitExigerLaFinDeLaPeriode() {
        // Arrange
        CreerContratCommande commande = commande("CA-1", Optional.of(DEBUT), Optional.empty(), List.of(sites()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fin", PERIODE_INVALIDE));
    }

    @Test
    void doitRefuserUneFinQuiPrecedeLeDebut() {
        // Arrange
        CreerContratCommande commande = commande("CA-1", Optional.of(FIN), Optional.of(DEBUT), List.of(sites()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fin", PERIODE_INVALIDE));
    }

    @Test
    void doitRefuserUnFournisseurQuiNEstPasUnFournisseurDuTenant() {
        // Arrange
        CreerContratCommande commande = new CreerContratCommande(locataire, new CreerContratCommande.Saisie(
                Optional.of(ReferencesTarificationFixes.CAMP.id()), "CA-1", Optional.of(DEBUT), Optional.of(FIN), List.of(sites())),
                TarificationFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fournisseurId", "tarification.contrat.fournisseur-inconnu"));
    }

    @Test
    void doitExigerAuMoinsUnSite() {
        // Arrange
        CreerContratCommande commande = commande("CA-1", Optional.of(DEBUT), Optional.of(FIN), List.of());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("siteIds", "tarification.contrat.sites-requis"));
    }

    @Test
    void doitRefuserUnSiteCiteDeuxFois() {
        // Arrange
        UUID camp = ReferencesTarificationFixes.CAMP.id();
        CreerContratCommande commande = commande("CA-1", Optional.of(DEBUT), Optional.of(FIN), List.of(camp, camp));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("siteIds", "tarification.contrat.site-en-double"));
    }

    @Test
    void doitRefuserUnNumeroDejaUtiliseDansLeTenant() {
        // Arrange
        creation.traiter(commande("CA-1", Optional.of(DEBUT), Optional.of(FIN), List.of(sites())));
        CreerContratCommande doublon = commande("ca-1", Optional.of(DEBUT), Optional.of(FIN), List.of(sites()));

        // Act & Assert
        assertThatExceptionOfType(NumeroContratDejaUtilise.class).isThrownBy(() -> creation.traiter(doublon));
    }

    @Test
    void doitExigerLaPermissionDEcrire() {
        // Arrange
        CreerContratGestionnaire horsPortee = gestionnaire(PorteeTarificationFixe.fermeeA(PermissionTarification.ECRIRE));
        CreerContratCommande commande = commande("CA-1", Optional.of(DEBUT), Optional.of(FIN), List.of(sites()));

        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(() -> horsPortee.traiter(commande));
    }

    private CreerContratGestionnaire gestionnaire(PorteeTarification portee) {
        return new CreerContratGestionnaire(contrats, new ReferencesTarificationFixes(), portee,
                new CreerContratGestionnaire.Outils(() -> ID, new HorlogeReglable(TarificationFabrique.INSTANT)));
    }

    private CreerContratCommande commande(String numero, Optional<LocalDate> debut, Optional<LocalDate> fin, List<UUID> sites) {
        return new CreerContratCommande(locataire, new CreerContratCommande.Saisie(Optional.of(CatalogueTarificationFixe.FOURNISSEUR.valeur()),
                numero, debut, fin, sites), TarificationFabrique.AUTEUR);
    }

    private static UUID[] sites() {
        return new UUID[] {ReferencesTarificationFixes.CAMP.id(), ReferencesTarificationFixes.CHANTIER.id()};
    }
}
