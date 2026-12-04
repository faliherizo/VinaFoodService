package ca.vinaitsolution.vinafoodservice.tarification.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.ConvenirPrixCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.ConvenirPrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.IdentifiantVersionVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.Contrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ContratIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.PrixDejaConvenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Tolerance;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.ContratRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.PorteeTarificationFixe;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Prix convenu d'un contrat sur doublures (VF-03, CA-10 ; EF-43) : article du fournisseur du contrat, erreurs ensemble, verrou, portée. */
class ConvenirPrixGestionnaireTest {

    private static final VersionAgregat V0 = VersionAgregat.INITIALE;

    private final LocataireId locataire = TarificationFabrique.locataire();
    private final ContratRepositoryMemoire contrats = new ContratRepositoryMemoire();
    private final ConvenirPrixGestionnaire convention = gestionnaire(PorteeTarificationFixe.ouverteA(PermissionTarification.ECRIRE));
    private final Contrat contrat = enregistre();

    @Test
    void doitAjouterLePrixConvenuALaVersionSuivante() {
        // Act
        IdentifiantVersionVue vue = convention.traiter(commande(" DN-2 ", "18.25", "2.5", V0));

        // Assert
        assertThat(vue).isEqualTo(new IdentifiantVersionVue(CatalogueTarificationFixe.DN_2.article().valeur(), 1));
    }

    @Test
    void doitEnregistrerLArticleLePrixEtLaTolerance() {
        // Act
        convention.traiter(commande("DN-2", "18.25", "2.5", V0));

        // Assert
        assertThat(contrats.charger(locataire, contrat.entete().id())).get().extracting(Contrat::prixConvenus, c -> c.revision().le())
                .containsExactly(List.of(new Contrat.PrixConvenu(CatalogueTarificationFixe.DN_2, TarificationFabrique.montant("18.25"),
                        new Tolerance(new BigDecimal("2.5")))), TarificationFabrique.INSTANT);
    }

    @Test
    void doitRendreToutesLesErreursEnsemble() {
        // Arrange
        ConvenirPrixCommande commande = commande(null, "0", "100.01", V0);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> convention.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class)).containsExactly(
                        new ErreurChamp("codeProduit", "tarification.prix-convenu.article-inconnu"),
                        new ErreurChamp("prix", "tarification.prix.invalide"),
                        new ErreurChamp("tolerance", "tarification.prix-convenu.tolerance-invalide"));
    }

    @Test
    void doitRefuserUnArticleDUnAutreFournisseurQueCeluiDuContrat() {
        // Arrange
        Contrat autre = TarificationFabrique.contrat(locataire);
        contrats.ajouter(autre);
        ConvenirPrixCommande commande = new ConvenirPrixCommande(locataire, autre.entete().id(),
                new ConvenirPrixCommande.Saisie("DN-1", BigDecimal.ONE, BigDecimal.ONE), V0, TarificationFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> convention.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("codeProduit", "tarification.prix-convenu.article-inconnu"));
    }

    @Test
    void doitRefuserUnArticleDejaConvenu() {
        // Arrange
        convention.traiter(commande("DN-2", "18.25", "2.5", V0));
        ConvenirPrixCommande encore = commande("DN-2", "19", "2.5", new VersionAgregat(1));

        // Act & Assert
        assertThatExceptionOfType(PrixDejaConvenu.class).isThrownBy(() -> convention.traiter(encore));
    }

    @Test
    void doitRefuserUnPrixPrepareSurUneVersionDepassee() {
        // Arrange
        convention.traiter(commande("DN-2", "18.25", "2.5", V0));
        ConvenirPrixCommande depassee = commande("DN-3", "4", "0", V0);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> convention.traiter(depassee));
    }

    @Test
    void doitRefuserUnContratInconnuDuTenant() {
        // Arrange
        ConvenirPrixCommande commande = new ConvenirPrixCommande(TarificationFabrique.locataire(), contrat.entete().id(),
                new ConvenirPrixCommande.Saisie("DN-1", BigDecimal.ONE, BigDecimal.ONE), V0, TarificationFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ContratIntrouvable.class).isThrownBy(() -> convention.traiter(commande));
    }

    @Test
    void doitExigerLaPermissionDEcrire() {
        // Arrange
        ConvenirPrixGestionnaire horsPortee = gestionnaire(PorteeTarificationFixe.fermeeA(PermissionTarification.ECRIRE));
        ConvenirPrixCommande commande = commande("DN-2", "18.25", "2.5", V0);

        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(() -> horsPortee.traiter(commande));
    }

    private Contrat enregistre() {
        Contrat neuf = Contrat.creer(new Contrat.Entete(new ContratId(UUID.randomUUID()), locataire, CatalogueTarificationFixe.FOURNISSEUR,
                TarificationFabrique.enteteContrat(locataire, "CA-1").conditions()), Set.of(TarificationFabrique.site()),
                TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT.minusSeconds(3600));
        contrats.ajouter(neuf);
        return neuf;
    }

    private ConvenirPrixGestionnaire gestionnaire(PorteeTarification portee) {
        return new ConvenirPrixGestionnaire(contrats, new CatalogueTarificationFixe(), portee,
                new HorlogeReglable(TarificationFabrique.INSTANT));
    }

    private ConvenirPrixCommande commande(String code, String prix, String tolerance, VersionAgregat versionLue) {
        return new ConvenirPrixCommande(locataire, contrat.entete().id(), new ConvenirPrixCommande.Saisie(code, new BigDecimal(prix),
                new BigDecimal(tolerance)), versionLue, TarificationFabrique.AUTEUR);
    }
}
