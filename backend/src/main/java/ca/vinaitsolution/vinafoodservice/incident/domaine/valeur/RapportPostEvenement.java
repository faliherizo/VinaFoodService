package ca.vinaitsolution.vinafoodservice.incident.domaine.valeur;

/** Rapport post-événement (CT-10.15.04 c) : causes, actions entreprises, mesures pour éviter un nouvel événement de même nature. */
public record RapportPostEvenement(String causes, String actions, String mesuresPreventives) {

    public RapportPostEvenement {
        if (!TexteRubrique.estValide(causes) || !TexteRubrique.estValide(actions) || !TexteRubrique.estValide(mesuresPreventives)) {
            throw new IllegalArgumentException("rapport incomplet ou trop long");
        }
    }
}
