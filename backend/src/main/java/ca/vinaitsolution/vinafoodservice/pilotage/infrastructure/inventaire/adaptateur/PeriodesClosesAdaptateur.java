package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.inventaire.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.PeriodesCloses;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueCloture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAnomaliesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Clôture des périodes servie à l'inventaire (VF-64, ADR 0167) : le mois civil, passé le délai que le tenant règle au contrôle
 * « modification après clôture ». Un tenant qui désactive ce contrôle ne tient aucune période pour close.
 */
@Component
public class PeriodesClosesAdaptateur implements PeriodesCloses {

    private final ParametresAnomaliesRepository parametres;

    public PeriodesClosesAdaptateur(ParametresAnomaliesRepository parametres) {
        this.parametres = parametres;
    }

    @Override
    public boolean estClose(LocataireId locataire, LocalDate jour, LocalDate aujourdhui) {
        ReglageAnomalie cloture = parametres.charger(locataire).orElseGet(() -> ParametresAnomalies.parDefaut(locataire))
                .reglage(TypeAnomalie.MODIFICATION_APRES_CLOTURE);
        return cloture.estActif() && PolitiqueCloture.estApresCloture(jour, aujourdhui, cloture.seuil());
    }
}
