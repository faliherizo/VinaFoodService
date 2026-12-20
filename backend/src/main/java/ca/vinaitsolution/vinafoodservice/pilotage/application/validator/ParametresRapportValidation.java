package ca.vinaitsolution.vinafoodservice.pilotage.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.EvolutionCoutsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ParametresRapportRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ParametresRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SerieEvolution;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periodicite;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;

import java.util.Arrays;
import java.util.Optional;
import java.util.OptionalInt;

/** Valide les paramètres d'un rapport ou d'une évolution, toutes les erreurs ensemble, par champ (400). */
public final class ParametresRapportValidation {

    public static final String RAPPORT_INVALIDE = "pilotage.rapport.rapport-invalide";
    public static final String PERIODICITE_INVALIDE = "pilotage.rapport.periodicite-invalide";
    public static final String PERIODE_INVALIDE = "pilotage.rapport.periode-invalide";
    public static final String AXE_INVALIDE = "pilotage.rapport.axe-invalide";
    public static final String AXE_INAPPLICABLE = "pilotage.rapport.axe-inapplicable";
    public static final String NOMBRE_INVALIDE = "pilotage.rapport.nombre-invalide";
    public static final int NOMBRE_MIN = 2;
    public static final int NOMBRE_MAX = 12;
    public static final int NOMBRE_PAR_DEFAUT = 6;

    private ParametresRapportValidation() {
    }

    public static ParametresRapport rapport(ParametresRapportRequete demande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<TypeRapport> rapport = valeur(erreurs, new Champ("rapport", RAPPORT_INVALIDE), demande.rapport(), TypeRapport.values());
        Optional<Periodicite> periodicite = valeur(erreurs, new Champ("periodicite", PERIODICITE_INVALIDE), demande.periodicite(), Periodicite.values());
        Optional<AxeConsolidation> axe = valeur(erreurs, new Champ("axe", AXE_INVALIDE), demande.axe(), AxeConsolidation.values());
        if (demande.periodes().a().isEmpty()) {
            erreurs.ajouter("periodeA", PERIODE_INVALIDE);
        }
        if (rapport.isPresent() && axe.isPresent() && !rapport.get().admet(axe.get())) {
            erreurs.ajouter("axe", AXE_INAPPLICABLE);
        }
        erreurs.verifier();
        Periodicite pas = periodicite.orElseThrow();
        return new ParametresRapport(rapport.orElseThrow(), pas, new ParametresRapport.Periodes(pas.periode(demande.periodes().a()
                .orElseThrow()), demande.periodes().b().map(pas::periode)), axe.orElseThrow(), demande.site());
    }

    public static SerieEvolution serie(EvolutionCoutsRequete.Serie demande, OptionalInt nombre) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<TypeRapport> rapport = valeur(erreurs, new Champ("rapport", RAPPORT_INVALIDE), demande.rapport(), TypeRapport.values());
        Optional<Periodicite> periodicite = valeur(erreurs, new Champ("periodicite", PERIODICITE_INVALIDE), demande.periodicite(), Periodicite.values());
        int periodes = nombre.orElse(NOMBRE_PAR_DEFAUT);
        if (periodes < NOMBRE_MIN || periodes > NOMBRE_MAX) {
            erreurs.ajouter("nombre", NOMBRE_INVALIDE);
        }
        erreurs.verifier();
        return new SerieEvolution(rapport.orElseThrow(), periodicite.orElseThrow(), periodes);
    }

    /** Champ de la demande et code de son erreur. */
    private record Champ(String nom, String code) {
    }

    private static <E extends Enum<E>> Optional<E> valeur(ErreursValidation erreurs, Champ champ, Optional<String> texte, E[] valeurs) {
        Optional<E> lue = texte.flatMap(nom -> Arrays.stream(valeurs).filter(valeur -> valeur.name().equals(nom)).findFirst());
        if (lue.isEmpty()) {
            erreurs.ajouter(champ.nom(), champ.code());
        }
        return lue;
    }
}
