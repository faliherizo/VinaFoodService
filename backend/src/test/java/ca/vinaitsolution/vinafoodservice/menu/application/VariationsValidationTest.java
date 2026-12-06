package ca.vinaitsolution.vinafoodservice.menu.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.SimulerRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.VariationsValidation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ModeVariation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RemplacementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPart;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPresences;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPrix;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Validation des variations saisies aux frontières (VF-20 ; OWASP A03, A04) : chaque erreur nomme {@code variations[rang].champ}. */
class VariationsValidationTest {

    private static final UUID A = UUID.fromString("00000000-0000-4000-8000-0000000000a1");
    private static final UUID B = UUID.fromString("00000000-0000-4000-8000-0000000000a2");
    private static final UUID DINER = UUID.fromString("00000000-0000-4000-8000-0000000000d1");

    private static SimulerRequete.Variation variation(String nature, SimulerRequete.Repas repas, SimulerRequete.Mets mets,
                                                      SimulerRequete.Valeur valeur) {
        return new SimulerRequete.Variation(nature, repas, mets, valeur);
    }

    private static SimulerRequete.Valeur valeur(String mode, String valeur) {
        return new SimulerRequete.Valeur(mode, valeur == null ? null : new BigDecimal(valeur), null, null);
    }

    private static List<ErreurChamp> erreurs(SimulerRequete.Variation... variations) {
        try {
            VariationsValidation.valider(List.of(variations));
            return List.of();
        } catch (ValidationEchouee echec) {
            return echec.erreurs();
        }
    }

    @Test
    void doitTraduireChaqueNatureDeVariation() {
        // Arrange
        List<SimulerRequete.Variation> saisies = List.of(
                variation("remplacement", new SimulerRequete.Repas(1, DINER), new SimulerRequete.Mets(A, B, null), null),
                variation("remplacement", null, new SimulerRequete.Mets(A, B, null), null),
                variation("presences", null, null, new SimulerRequete.Valeur("POURCENTAGE", new BigDecimal("10"), DINER, null)),
                variation("prix", null, null, new SimulerRequete.Valeur(null, new BigDecimal("-5"), null, A)),
                variation("part", null, new SimulerRequete.Mets(null, null, B), valeur(null, "40")));

        // Act
        Variations variations = VariationsValidation.valider(saisies);

        // Assert
        assertThat(variations.liste()).containsExactly(
                new RemplacementMets(Optional.of(new RepasDuCycle(1, new TypeRepasId(DINER))), new RecetteId(A), new RecetteId(B)),
                new RemplacementMets(Optional.empty(), new RecetteId(A), new RecetteId(B)),
                new VariationPresences(ModeVariation.POURCENTAGE, new BigDecimal("10"), Optional.of(DINER)),
                new VariationPrix(A, new BigDecimal("-5")),
                new VariationPart(new RecetteId(B), new BigDecimal("40")));
    }

    @Test
    void doitRefuserPlusDeDixVariations() {
        // Arrange
        List<SimulerRequete.Variation> onze = Collections.nCopies(Variations.MAXIMUM + 1, variation("presences", null, null,
                valeur("ABSOLU", "1")));

        // Act & Assert
        assertThatThrownBy(() -> VariationsValidation.valider(onze)).isInstanceOf(ValidationEchouee.class)
                .satisfies(echec -> assertThat(((ValidationEchouee) echec).erreurs())
                        .containsExactly(new ErreurChamp("variations", Variations.TROP_NOMBREUSES)));
    }

    @Test
    void doitNommerUneNatureAbsenteOuInconnue() {
        // Act
        List<ErreurChamp> erreurs = erreurs(variation(null, null, null, null), variation("meteo", null, null, null));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("variations[0].nature", VariationsValidation.NATURE_INCONNUE),
                new ErreurChamp("variations[1].nature", VariationsValidation.NATURE_INCONNUE));
    }

    @Test
    void doitExigerUnModeConnuEtUneValeurPourLesPresences() {
        // Act
        List<ErreurChamp> erreurs = erreurs(variation("presences", null, null, null), variation("presences", null, null, valeur("DOUBLE", "1")),
                variation("presences", null, null, valeur("ABSOLU", null)), variation("presences", null, null, valeur("POURCENTAGE", "500")));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("variations[0].mode", VariationsValidation.MODE_INCONNU),
                new ErreurChamp("variations[1].mode", VariationsValidation.MODE_INCONNU),
                new ErreurChamp("variations[2].valeur", VariationsValidation.CHAMP_EXIGE),
                new ErreurChamp("variations[3].valeur", VariationPresences.HORS_BORNES));
    }

    @Test
    void doitExigerLeJourEtLeTypeDeRepasEnsemble() {
        // Act
        List<ErreurChamp> erreurs = erreurs(variation("remplacement", new SimulerRequete.Repas(1, null), new SimulerRequete.Mets(A, B, null), null),
                variation("remplacement", new SimulerRequete.Repas(null, DINER), new SimulerRequete.Mets(A, B, null), null));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("variations[0].typeRepasId", VariationsValidation.REPAS_INCOMPLET),
                new ErreurChamp("variations[1].jour", VariationsValidation.REPAS_INCOMPLET));
    }

    @Test
    void doitExigerLesMetsDUnRemplacementDistincts() {
        // Act
        List<ErreurChamp> erreurs = erreurs(variation("remplacement", null, null, null),
                variation("remplacement", null, new SimulerRequete.Mets(A, null, null), null),
                variation("remplacement", null, new SimulerRequete.Mets(A, A, null), null));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("variations[0].remplaceId", VariationsValidation.CHAMP_EXIGE),
                new ErreurChamp("variations[1].proposeId", VariationsValidation.CHAMP_EXIGE),
                new ErreurChamp("variations[2].proposeId", RemplacementMets.IDENTIQUES));
    }

    @Test
    void doitExigerLaDenreeEtLaValeurDUnPrix() {
        // Act
        List<ErreurChamp> erreurs = erreurs(variation("prix", null, null, null), variation("prix", null, null,
                new SimulerRequete.Valeur(null, null, null, A)), variation("prix", null, null, new SimulerRequete.Valeur(null,
                new BigDecimal("-95"), null, A)));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("variations[0].denreeId", VariationsValidation.CHAMP_EXIGE),
                new ErreurChamp("variations[1].valeur", VariationsValidation.CHAMP_EXIGE),
                new ErreurChamp("variations[2].valeur", VariationPrix.HORS_BORNES));
    }

    @Test
    void doitExigerLeMetsEtLaValeurDUnePart() {
        // Act
        List<ErreurChamp> erreurs = erreurs(variation("part", null, null, valeur(null, "10")),
                variation("part", null, new SimulerRequete.Mets(null, null, A), null),
                variation("part", null, new SimulerRequete.Mets(null, null, A), valeur(null, "120")));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("variations[0].metsId", VariationsValidation.CHAMP_EXIGE),
                new ErreurChamp("variations[1].valeur", VariationsValidation.CHAMP_EXIGE),
                new ErreurChamp("variations[2].valeur", VariationPart.HORS_BORNES));
    }
}
