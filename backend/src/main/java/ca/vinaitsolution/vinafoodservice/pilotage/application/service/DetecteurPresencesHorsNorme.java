package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSite;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesReellesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Présences réelles hors norme (EF-63) : chaque présence d'un jour examiné, comparée à celles du même repas des J jours précédents. */
public class DetecteurPresencesHorsNorme implements DetecteurAnomalies {

    private final PresencesReellesPilotage presences;
    private final ObjetsSaisis objets;

    public DetecteurPresencesHorsNorme(PresencesReellesPilotage presences, ObjetsSaisis objets) {
        this.presences = Objects.requireNonNull(presences, "presences");
        this.objets = Objects.requireNonNull(objets, "objets");
    }

    @Override
    public String code() {
        return "presences-hors-norme";
    }

    @Override
    public TypeAnomalie type() {
        return TypeAnomalie.ECART_HORS_NORME;
    }

    @Override
    public Set<String> permissions() {
        return Set.of(LECTURE_PREVISION);
    }

    @Override
    public List<Anomalie> detecter(ContexteDetection contexte) {
        FenetreDetection fenetre = contexte.fenetre();
        return SeriesHorsNorme.detecter(presences.presences(contexte.locataire(), new CriteresJoursSite(contexte.site().id(),
                        fenetre.depuis().minusDays(contexte.reglage().fenetre()), fenetre.aujourdhui())),
                new SeriesHorsNorme.Cadre(NatureObjetAnomalie.PRESENCE, contexte, objets.libelles(contexte.locataire())));
    }
}
