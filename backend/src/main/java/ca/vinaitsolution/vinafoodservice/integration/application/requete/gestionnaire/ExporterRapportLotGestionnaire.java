package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.integration.application.port.LotRepriseLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.port.RenduReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ExporterRapportLotRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.CiblesReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FichierRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.List;
import java.util.Optional;

/** Rapport d'erreurs d'un lot à télécharger, en CSV sans formule (VF-29) ; vide si le lot est inconnu ou d'un autre tenant. */
public class ExporterRapportLotGestionnaire {

    private final LotRepriseLecture lecture;
    private final RenduReprise rendu;
    private final CiblesReprise cibles;
    private final PorteeReprise portee;

    public ExporterRapportLotGestionnaire(LotRepriseLecture lecture, RenduReprise rendu, CiblesReprise cibles, PorteeReprise portee) {
        this.lecture = lecture;
        this.rendu = rendu;
        this.cibles = cibles;
        this.portee = portee;
    }

    public Optional<FichierRepriseVue> traiter(ExporterRapportLotRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return lecture.rapport(requete.locataire(), requete.lot()).map(rapport -> rendu.rapport(rapport, cibles.cible(rapport.type())
                .map(cible -> cible.gabarit().colonnes()).orElse(List.of()), requete.langue()));
    }
}
