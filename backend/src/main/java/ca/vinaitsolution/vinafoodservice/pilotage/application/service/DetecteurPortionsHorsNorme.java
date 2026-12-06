package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSite;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PortionsServiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Portions servies hors norme (EF-63) : le total servi d'un repas d'un jour examiné, comparé à celui du même repas des J jours précédents. */
public class DetecteurPortionsHorsNorme implements DetecteurAnomalies {

    private final PortionsServiesPilotage portions;
    private final ObjetsSaisis objets;

    public DetecteurPortionsHorsNorme(PortionsServiesPilotage portions, ObjetsSaisis objets) {
        this.portions = Objects.requireNonNull(portions, "portions");
        this.objets = Objects.requireNonNull(objets, "objets");
    }

    @Override
    public String code() {
        return "portions-hors-norme";
    }

    @Override
    public TypeAnomalie type() {
        return TypeAnomalie.ECART_HORS_NORME;
    }

    @Override
    public Set<String> permissions() {
        return Set.of(LECTURE_PRODUCTION);
    }

    @Override
    public List<Anomalie> detecter(ContexteDetection contexte) {
        FenetreDetection fenetre = contexte.fenetre();
        return SeriesHorsNorme.detecter(portions.portions(contexte.locataire(), new CriteresJoursSite(contexte.site().id(),
                        fenetre.depuis().minusDays(contexte.reglage().fenetre()), fenetre.aujourdhui())),
                new SeriesHorsNorme.Cadre(NatureObjetAnomalie.PRODUCTION, contexte, objets.libelles(contexte.locataire())));
    }
}
