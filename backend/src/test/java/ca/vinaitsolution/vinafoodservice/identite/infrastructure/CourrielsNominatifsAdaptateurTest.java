package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CourrielsNominatifs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Adresses nominatives publiées par l'identité (VF-59) : compte local actif seulement, dans la portée du tenant (RLS). */
class CourrielsNominatifsAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private CourrielsNominatifs courriels;
    private final UUID locataire = UUID.randomUUID();
    private final UUID autre = UUID.randomUUID();

    @BeforeEach
    void preparer() {
        utilisateur(locataire, "chef", true, "chef@exemple-fictif.example");
        utilisateur(locataire, "desactive", false, "ancien@exemple-fictif.example");
        utilisateur(locataire, "federe", true, null);
        utilisateur(autre, "gerant", true, "gerant@exemple-fictif.example");
    }

    @Test
    void doitRendreLAdresseDuCompteLocalActifSeulement() {
        // Act
        Map<String, String> adresses = courriels.courriels(new LocataireId(locataire), Set.of("chef", "desactive", "federe", "gerant"));

        // Assert
        assertThat(adresses).containsExactly(Map.entry("chef", "chef@exemple-fictif.example"));
        assertThat(courriels.courriel(new LocataireId(locataire), new Acteur("chef"))).contains("chef@exemple-fictif.example");
        assertThat(courriels.courriel(new LocataireId(locataire), new Acteur("federe"))).isEmpty();
        assertThat(courriels.courriels(new LocataireId(locataire), Set.of())).isEmpty();
    }

    @Test
    void doitRefuserUneLectureTropVaste() {
        // Arrange
        Set<String> sujets = IntStream.rangeClosed(0, CourrielsNominatifs.SUJETS_MAX).mapToObj(Integer::toString).collect(Collectors.toSet());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> courriels.courriels(new LocataireId(locataire), sujets))
                .withMessageContaining("au plus " + CourrielsNominatifs.SUJETS_MAX);
    }

    private static void utilisateur(UUID tenant, String sujet, boolean actif, String courriel) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif) VALUES (:l, :i, :s, :s, :a)
                """).param("l", tenant).param("i", id).param("s", sujet).param("a", actif).update();
        if (courriel != null) {
            proprietaire().sql("INSERT INTO identite.compte_local (locataire_id, utilisateur_id, courriel) VALUES (:l, :i, :c)")
                    .param("l", tenant).param("i", id).param("c", courriel).update();
        }
    }
}
