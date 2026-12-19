package ca.vinaitsolution.vinafoodservice.commun.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.DonneesExclues;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.DonneeExclueVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class DonneesExcluesMemoireTest implements DonneesExcluesContrat {

    private final DonneesExcluesMemoire memoire = new DonneesExcluesMemoire();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId autre = new LocataireId(UUID.randomUUID());

    @Override
    public DonneesExclues exclusions() {
        return memoire;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }

    @Override
    public LocataireId autreLocataire() {
        return autre;
    }

    @Override
    public void exclure(LocataireId tenant, DonneeExclueVue donnee) {
        memoire.exclure(tenant, donnee);
    }

    @Test
    void doitRefuserUneLectureTropVaste() {
        // Arrange
        UUID site = UUID.randomUUID();
        IntStream.rangeClosed(0, DonneesExclues.EXCLUSIONS_MAX).forEach(rang -> memoire.exclure(locataire, new DonneeExclueVue(
                DonneeExclueVue.Nature.PRESENCE, site, JOUR, UUID.randomUUID())));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> memoire.exclues(locataire, new DonneesExclues.Demande(Set.of(site), JOUR,
                JOUR)));
    }
}
