package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteObjetVue;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Classement d'une perte vue du pilotage (VF-98) : la catégorie et la cause sont toujours connues. */
class ClassementPerteTest {

    @Test
    void doitRefuserUnClassementSansCause() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new PerteObjetVue.Classement(UUID.randomUUID(), null)).withMessage("causeId");
    }

    @Test
    void doitRefuserUnClassementSansCategorie() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new PerteObjetVue.Classement(null, UUID.randomUUID()))
                .withMessage("categorieId");
    }
}
