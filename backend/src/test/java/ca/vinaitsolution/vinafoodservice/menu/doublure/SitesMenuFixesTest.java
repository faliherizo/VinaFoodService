package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.menu.application.port.SitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** La doublure des sites respecte le contrat du port (VF-90). */
class SitesMenuFixesTest implements SitesMenuContrat {

    private final SitesMenuFixes fixes = SitesMenuFixes.ouverts(SANS_TYPE).avecType(CAMP, CAMP_ELOIGNE);

    @Override
    public SitesMenu sites() {
        return fixes;
    }

    @Test
    void doitCompterLesLecturesDeType() {
        // Arrange
        fixes.typeSite(LOCATAIRE, new SiteId(CAMP));

        // Act
        int lectures = fixes.lecturesDeType();

        // Assert
        assertThat(lectures).isEqualTo(1);
    }
}
