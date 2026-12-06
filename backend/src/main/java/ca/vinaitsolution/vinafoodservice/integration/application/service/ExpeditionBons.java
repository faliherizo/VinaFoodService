package ca.vinaitsolution.vinafoodservice.integration.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CapaciteNonOfferte;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiBonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Echange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEchange;

import java.time.Instant;
import java.util.Optional;

/**
 * Essai d'envoi d'un bon réservé (EF-37, ADR 0157), hors transaction : un connecteur retiré ou désactivé fait échouer l'essai ; un
 * disjoncteur ouvert le diffère sans le compter ; un échec programme la reprise suivante ou l'abandon ; un accusé termine l'envoi.
 */
public class ExpeditionBons {

    private final ConnecteurRepository connecteurs;
    private final EnvoiBonRepository envois;
    private final ConnecteursDisponibles disponibles;
    private final Suivi suivi;

    /** Suivi des échanges et horloge. */
    public record Suivi(SuiviEchanges echanges, Horloge horloge) {
    }

    public ExpeditionBons(ConnecteurRepository connecteurs, EnvoiBonRepository envois, ConnecteursDisponibles disponibles, Suivi suivi) {
        this.connecteurs = connecteurs;
        this.envois = envois;
        this.disponibles = disponibles;
        this.suivi = suivi;
    }

    public void expedier(EnvoiBon envoi) {
        Instant maintenant = suivi.horloge().maintenant();
        Optional<Connecteur> connecteur = connecteurs.charger(envoi.locataire(), envoi.destination().fournisseur())
                .filter(trouve -> trouve.assure(Capacite.BONS));
        if (connecteur.isEmpty()) {
            envois.enregistrer(envoi.echouer(CapaciteNonOfferte.CODE, maintenant, suivi.echanges().politique()));
            return;
        }
        try {
            suivi.echanges().executer(connecteur.get(), new SuiviEchanges.Appel<>(TypeEchange.BON, () -> envoyer(connecteur.get(), envoi),
                    envoye -> new Echange.Resume(1, 0, Optional.empty(), Optional.of(envoye.destination().numeroCommande()))));
            envois.enregistrer(envoi.reussir(suivi.horloge().maintenant()));
        } catch (EchangeEchoue echec) {
            envois.enregistrer(EchangeEchoue.DISJONCTEUR.equals(echec.code())
                    ? envoi.differer(maintenant.plus(suivi.echanges().politique().pauseDisjoncteur()))
                    : envoi.echouer(echec.code(), maintenant, suivi.echanges().politique()));
        }
    }

    private EnvoiBon envoyer(Connecteur connecteur, EnvoiBon envoi) {
        disponibles.exiger(connecteur.parametres().protocole()).envoyerBon(connecteur, envoi);
        return envoi;
    }
}
