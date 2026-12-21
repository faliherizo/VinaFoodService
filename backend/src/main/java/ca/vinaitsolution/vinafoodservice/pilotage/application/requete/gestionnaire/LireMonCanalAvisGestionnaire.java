package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.CourrielsNominatifs;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.MonCanalAvisRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.CanalAvisVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.CanalCourrielAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.CanauxCourrielAvisRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LangueAvis;

import java.util.Objects;
import java.util.Optional;

/** Canal de mes avis d'alertes (VF-59) : mon adresse nominative, mon consentement et le plafond du tenant. */
public class LireMonCanalAvisGestionnaire {

    private final CanauxCourrielAvisRepository canaux;
    private final CourrielsNominatifs courriels;

    public LireMonCanalAvisGestionnaire(CanauxCourrielAvisRepository canaux, CourrielsNominatifs courriels) {
        this.canaux = Objects.requireNonNull(canaux, "canaux");
        this.courriels = Objects.requireNonNull(courriels, "courriels");
    }

    @LectureComposeeBornee(borne = "le canal d'une personne, son adresse et le plafond du tenant")
    public CanalAvisVue traiter(MonCanalAvisRequete requete) {
        Optional<CanalCourrielAvis.Etat> etat = canaux.charger(requete.locataire(), requete.personne().sujet()).map(CanalCourrielAvis::etat);
        Optional<CanalCourrielAvis.Consentement> consentement = etat.flatMap(CanalCourrielAvis.Etat::consentement);
        return new CanalAvisVue(courriels.courriel(requete.locataire(), requete.personne()),
                consentement.map(CanalCourrielAvis.Consentement::le), etat.flatMap(CanalCourrielAvis.Etat::retireLe),
                consentement.map(CanalCourrielAvis.Consentement::langue).orElse(LangueAvis.DEFAUT).etiquette(),
                canaux.plafond(requete.locataire()).parJour());
    }
}
