package ca.vinaitsolution.vinafoodservice.integration.domaine;

import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.AvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.AvisIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.AvisNonAuthentifie;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CapaciteNonOfferte;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CommandeNonRattachee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.ConnecteurIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangesHorsPortee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EnvoiIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EnvoiNonRelancable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.FournisseurNonConnectable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.service.ComparaisonAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Ecart;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SanteConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEcart;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Comparaison d'un avis de livraison à sa commande (EF-41, ADR 0158) : chaque ligne annoncée est conforme, d'une autre quantité,
 * substituée ou non commandée ; chaque ligne commandée non annoncée manque. Santé du connecteur et disjoncteur.
 */
class ComparaisonAvisTest {

    @Test
    void doitConstaterChaqueTypeDEcart() {
        // Arrange
        List<LigneAvis> annoncees = List.of(EchangesFabrique.ligne("DN-1", "3"), EchangesFabrique.ligne("DN-2", "1"),
                EchangesFabrique.substitut("DN-9", "2", "DN-3"), EchangesFabrique.ligne("DN-8", "1"),
                EchangesFabrique.substitut("DN-7", "1", "DN-6"));

        // Act
        List<Ecart> ecarts = ComparaisonAvis.comparer(List.of(EchangesFabrique.commandee("DN-1", "3.000"),
                EchangesFabrique.commandee("DN-2", "2"), EchangesFabrique.commandee("DN-3", "2"), EchangesFabrique.commandee("DN-4", "5")),
                annoncees);

        // Assert
        assertThat(ecarts).extracting(Ecart::type).containsExactly(TypeEcart.CONFORME, TypeEcart.QUANTITE, TypeEcart.SUBSTITUTION,
                TypeEcart.NON_COMMANDE, TypeEcart.NON_COMMANDE, TypeEcart.MANQUANT);
    }

    @Test
    void doitTraiterUnSubstitutDuMemeCodeQueLArticleCommandeCommeNonCommandeSansLeCouvrir() {
        // Arrange
        List<LigneAvis> annoncees = List.of(EchangesFabrique.substitut("DN-1", "1", "DN-5"));

        // Act
        List<Ecart> ecarts = ComparaisonAvis.comparer(List.of(EchangesFabrique.commandee("DN-1", "1")), annoncees);

        // Assert
        assertThat(ecarts).extracting(Ecart::type).containsExactly(TypeEcart.NON_COMMANDE, TypeEcart.MANQUANT);
    }

    @Test
    void doitRetenirLaPremiereLigneCommandeeDUnCodeRepete() {
        // Act
        List<Ecart> ecarts = ComparaisonAvis.comparer(List.of(EchangesFabrique.commandee("DN-1", "1"),
                EchangesFabrique.commandee("DN-1", "4")), List.of(EchangesFabrique.ligne("DN-1", "1")));

        // Assert
        assertThat(ecarts).extracting(Ecart::type).containsExactly(TypeEcart.CONFORME);
    }

    @Test
    void doitDireConformeSeulementSansAucunEcart() {
        // Arrange
        Ecart conforme = new Ecart(TypeEcart.CONFORME, Optional.of(EchangesFabrique.commandee("DN-1", "1")),
                Optional.of(EchangesFabrique.ligne("DN-1", "1")));
        Ecart manquant = new Ecart(TypeEcart.MANQUANT, Optional.of(EchangesFabrique.commandee("DN-2", "1")), Optional.empty());

        // Act
        List<Boolean> verdicts = List.of(ComparaisonAvis.estConforme(List.of(conforme)),
                ComparaisonAvis.estConforme(List.of(conforme, manquant)));

        // Assert
        assertThat(verdicts).containsExactly(true, false);
    }

    @Test
    void doitRattacherUnAvisASaCommandeEtSonSite() {
        // Arrange
        UUID site = UUID.randomUUID();

        // Act
        AvisLivraison avis = EchangesFabrique.avis(EchangesFabrique.locataire(), EchangesFabrique.fournisseur(), site,
                EchangesFabrique.contenu("ASN-1", EchangesFabrique.ligne("DN-1", "1")));

        // Assert
        assertThat(avis.rattachement().site()).isEqualTo(site);
    }

    @Test
    void doitOuvrirLeDisjoncteurAuSeuilDEchecsConsecutifs() {
        // Arrange
        PolitiqueResilience politique = PolitiqueResilience.PAR_DEFAUT;
        SanteConnecteur.Echec echec = new SanteConnecteur.Echec(EchangesFabrique.LE, EchangeEchoue.RESEAU);
        SanteConnecteur deux = SanteConnecteur.NEUVE.apresEchec(echec, politique).apresEchec(echec, politique);

        // Act
        SanteConnecteur trois = deux.apresEchec(echec, politique);

        // Assert
        assertThat(List.of(deux.estOuvert(EchangesFabrique.LE), trois.estOuvert(EchangesFabrique.LE),
                trois.estOuvert(EchangesFabrique.LE.plus(Duration.ofMinutes(15))), trois.estEnErreur()))
                .containsExactly(false, true, false, true);
    }

    @Test
    void doitRefermerLeDisjoncteurAuSucces() {
        // Arrange
        PolitiqueResilience politique = new PolitiqueResilience(Duration.ofMinutes(1), Duration.ofMinutes(1), 1, 1, Duration.ofHours(1));
        SanteConnecteur ouvert = SanteConnecteur.NEUVE.apresEchec(new SanteConnecteur.Echec(EchangesFabrique.LE, EchangeEchoue.DELAI),
                politique);
        Instant le = EchangesFabrique.LE.plusSeconds(10);

        // Act
        SanteConnecteur referme = ouvert.apresSucces(le);

        // Assert
        assertThat(List.of(referme.estOuvert(le), referme.estEnErreur(), referme.dernierSucces(), referme.dernierEchec().isPresent()))
                .containsExactly(false, false, Optional.of(le), true);
    }

    @Test
    void doitProgrammerLeProchainTirage() {
        // Arrange
        Optional<Instant> tirage = Optional.of(EchangesFabrique.LE.plusSeconds(3600));

        // Act
        SanteConnecteur programmee = SanteConnecteur.NEUVE.programmer(tirage);

        // Assert
        assertThat(programmee.prochainTirage()).isEqualTo(tirage);
    }

    @Test
    void doitRefuserDesEchecsConsecutifsNegatifs() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new SanteConnecteur(Optional.empty(), Optional.empty(), -1,
                Optional.empty(), Optional.empty()));
    }

    @Test
    void doitPorterUnCodeStableParRefus() {
        // Act
        List<String> codes = List.of(new AvisIntrouvable().code(), new AvisNonAuthentifie().code(), new CapaciteNonOfferte().code(),
                new CommandeNonRattachee().code(), new ConnecteurIntrouvable().code(), new EchangesHorsPortee().code(),
                new EnvoiIntrouvable().code(), new EnvoiNonRelancable().code(), new FournisseurNonConnectable().code(),
                new EchangeEchoue(EchangeEchoue.DISJONCTEUR).code());

        // Assert
        assertThat(codes).allMatch(code -> code.startsWith("integration.echanges.")).doesNotHaveDuplicates();
    }
}
