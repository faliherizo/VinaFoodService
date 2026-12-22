package ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion;

import ca.vinaitsolution.vinafoodservice.support.Recepteurs;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.support.Recepteurs.attendre;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Contrat de la diffusion entre instances (ADR 0194), à exécuter contre l'adaptateur de chaque SGBD et contre la doublure en mémoire.
 * Chaque essai prend un canal qui lui est propre : les instances d'un même support ne se gênent pas.
 */
public interface DiffusionEntreInstancesContrat {

    /** Une instance de plus, reliée au même support que les précédentes de l'essai (une autre instance de l'API). */
    DiffusionEntreInstances instance();

    TransactionTemplate transaction();

    @Test
    default void doitPrevenirLeRecepteurDesQueLEcouteEstEffective() {
        // Arrange
        Recepteurs.Memoire recepteur = new Recepteurs.Memoire();

        // Act
        instance().ecouter(canal(), recepteur);

        // Assert
        assertThat(attendre(() -> recepteur.reprises.get() == 1)).isTrue();
    }

    @Test
    default void doitLivrerUnMessageAChaqueInstanceQuiEcouteLeCanal() {
        // Arrange
        String canal = canal();
        Recepteurs.Memoire premiere = ecoute(instance(), canal);
        Recepteurs.Memoire seconde = ecoute(instance(), canal);
        DiffusionEntreInstances emettrice = instance();

        // Act
        emettrice.publier(canal, "tenant sujet");

        // Assert
        assertThat(attendre(() -> premiere.messages.size() == 1 && seconde.messages.size() == 1)).isTrue();
        assertThat(List.of(premiere.messages.getFirst(), seconde.messages.getFirst())).containsOnly("tenant sujet");
    }

    @Test
    default void doitNeLivrerQuALaValidationDeLaTransaction() {
        // Arrange
        String canal = canal();
        Recepteurs.Memoire recepteur = ecoute(instance(), canal);
        DiffusionEntreInstances emettrice = instance();

        // Act
        List<String> avantValidation = transaction().execute(statut -> {
            emettrice.publier(canal, "valide");
            Recepteurs.patienter();
            return List.copyOf(recepteur.messages);
        });

        // Assert
        assertThat(avantValidation).isEmpty();
        assertThat(attendre(() -> recepteur.messages.equals(List.of("valide")))).isTrue();
    }

    @Test
    default void doitNeRienLivrerDUneTransactionAnnulee() {
        // Arrange
        String canal = canal();
        Recepteurs.Memoire recepteur = ecoute(instance(), canal);
        DiffusionEntreInstances emettrice = instance();

        // Act
        transaction().executeWithoutResult(statut -> {
            emettrice.publier(canal, "annule");
            statut.setRollbackOnly();
        });

        // Assert
        Recepteurs.patienter();
        assertThat(recepteur.messages).isEmpty();
    }

    @Test
    default void doitLivrerDansLOrdreDePublication() {
        // Arrange
        String canal = canal();
        Recepteurs.Memoire recepteur = ecoute(instance(), canal);
        DiffusionEntreInstances emettrice = instance();
        emettrice.publier(canal, "premier");

        // Act
        emettrice.publier(canal, "second");

        // Assert
        assertThat(attendre(() -> recepteur.messages.size() == 2)).isTrue();
        assertThat(recepteur.messages).containsExactly("premier", "second");
    }

    @Test
    default void doitNeRienLivrerAuRecepteurDUnAutreCanal() {
        // Arrange
        String canal = canal();
        Recepteurs.Memoire autre = ecoute(instance(), canal());
        Recepteurs.Memoire temoin = ecoute(instance(), canal);

        // Act
        instance().publier(canal, "pour le canal seul");

        // Assert
        assertThat(attendre(() -> temoin.messages.size() == 1)).isTrue();
        assertThat(autre.messages).isEmpty();
    }

    @Test
    default void doitNeRienLivrerApresLaFermetureDeLEcoute() {
        // Arrange
        String canal = canal();
        DiffusionEntreInstances ecoutante = instance();
        Recepteurs.Memoire ferme = new Recepteurs.Memoire();
        DiffusionEntreInstances.Ecoute ecoute = ecoutante.ecouter(canal, ferme);
        Recepteurs.Memoire temoin = ecoute(ecoutante, canal);
        ecoute.close();

        // Act
        instance().publier(canal, "après la fermeture");

        // Assert
        assertThat(attendre(() -> temoin.messages.size() == 1)).isTrue();
        assertThat(ferme.messages).isEmpty();
    }

    @Test
    default void doitContinuerDeLivrerApresUnRecepteurEnEchec() {
        // Arrange
        String canal = canal();
        DiffusionEntreInstances ecoutante = instance();
        Recepteurs.Memoire enEchec = ecoute(ecoutante, canal, new Recepteurs.Memoire(true));
        Recepteurs.Memoire temoin = ecoute(ecoutante, canal);
        DiffusionEntreInstances emettrice = instance();
        emettrice.publier(canal, "premier");

        // Act
        emettrice.publier(canal, "second");

        // Assert
        assertThat(attendre(() -> temoin.messages.size() == 2 && enEchec.messages.size() == 2)).isTrue();
    }

    @Test
    default void doitRefuserDePublierSurUnCanalMalForme() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> instance().publier("canal; DROP TABLE x", "message"))
                .withMessageNotContaining("DROP");
    }

    @Test
    default void doitRefuserUnCanalNul() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> instance().publier(null, "message"));
    }

    @Test
    default void doitRefuserDEcouterUnCanalMalForme() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> instance().ecouter("Canal", new Recepteurs.Memoire()));
    }

    @Test
    default void doitRefuserUnMessageVide() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> instance().publier(canal(), ""));
    }

    @Test
    default void doitRefuserUnMessageDePlusDeMilleOctets() {
        // Arrange
        String message = "é".repeat(DiffusionEntreInstances.OCTETS_MAX / 2 + 1);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> instance().publier(canal(), message))
                .withMessageNotContaining("é");
    }

    @Test
    default void doitLivrerUnMessageDeMilleOctets() {
        // Arrange
        String canal = canal();
        Recepteurs.Memoire recepteur = ecoute(instance(), canal);
        String message = "é".repeat(DiffusionEntreInstances.OCTETS_MAX / 2);

        // Act
        instance().publier(canal, message);

        // Assert
        assertThat(attendre(() -> recepteur.messages.equals(List.of(message)))).isTrue();
    }

    private static String canal() {
        return "essai_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static Recepteurs.Memoire ecoute(DiffusionEntreInstances instance, String canal) {
        return ecoute(instance, canal, new Recepteurs.Memoire());
    }

    /** Inscrit le récepteur et attend que l'écoute soit effective : ce qui est publié ensuite lui est livré. */
    private static Recepteurs.Memoire ecoute(DiffusionEntreInstances instance, String canal, Recepteurs.Memoire recepteur) {
        instance.ecouter(canal, recepteur);
        if (!attendre(() -> recepteur.reprises.get() > 0)) {
            throw new IllegalStateException("écoute non établie");
        }
        return recepteur;
    }
}
