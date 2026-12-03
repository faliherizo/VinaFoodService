package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AutoAttributionInterdite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueAttribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueAttribution.Demandeur;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;

/** Séparation des pouvoirs (ADR 0037) : un rôle est attribué par une autre personne, sauf au démarrage du tenant. */
class PolitiqueAttributionTest {

    private final Utilisateur cible = IdentiteFabrique.utilisateur(new LocataireId(UUID.randomUUID()), "cible");

    @ParameterizedTest
    @CsvSource({"autre,false,5", "autre,true,1", "cible,true,1", "cible,true,0"})
    void doitAdmettreUneAutrePersonneOuLeDemarrage(String sujet, boolean initial, long actifs) {
        // Act & Assert
        assertThatNoException().isThrownBy(() -> PolitiqueAttribution.verifier(cible, new Demandeur(sujet, initial, actifs)));
    }

    @ParameterizedTest
    @CsvSource({"cible,false,1", "cible,true,2", "cible,false,2"})
    void doitRefuserDeSAttribuerUnRole(String sujet, boolean initial, long actifs) {
        // Act & Assert
        assertThatExceptionOfType(AutoAttributionInterdite.class)
                .isThrownBy(() -> PolitiqueAttribution.verifier(cible, new Demandeur(sujet, initial, actifs)));
    }
}
