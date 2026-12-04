package ca.vinaitsolution.vinafoodservice.recette.domaine.entite;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.JalonsVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Transitions d'une version (ADR 0113) : seul un brouillon change de contenu ou s'active, seule une active est remplacée. */
class VersionRecetteTest {

    private static final ContenuVersion INITIAL = ContenuVersion.initial(new Portions(10));
    private static final VersionRecette ACTIVE = new VersionRecette(1, EtatVersion.ACTIVE, INITIAL,
            JalonsVersion.creeeLe(RecetteFabrique.INSTANT));
    private static final VersionRecette BROUILLON = VersionRecette.brouillon(2, INITIAL, RecetteFabrique.INSTANT);

    @Test
    void doitRefuserDeChangerLeContenuDUneVersionActive() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> ACTIVE.avecContenu(RecetteFabrique.complet()))
                .withMessageContaining("BROUILLON attendu");
    }

    @Test
    void doitRefuserDActiverUneVersionDejaActive() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> ACTIVE.activee(RecetteFabrique.INSTANT));
    }

    @Test
    void doitRefuserDeRemplacerUnBrouillon() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> BROUILLON.remplacee(RecetteFabrique.INSTANT))
                .withMessageContaining("ACTIVE attendu");
    }
}
