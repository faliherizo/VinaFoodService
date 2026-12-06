package ca.vinaitsolution.vinafoodservice.integration.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SanteConnecteur;

import java.time.Instant;
import java.util.function.Supplier;

/**
 * Suivi des appels au système comptable (VF-27, ADR 0161) : le disjoncteur ouvert empêche l'appel ; chaque appel tient la santé du
 * connecteur financier. L'appel se fait hors de toute transaction ; seule l'écriture de la santé a la sienne.
 */
public class SuiviComptable {

    private final ConnecteurComptableRepository connecteurs;
    private final Horloge horloge;
    private final PolitiqueResilience politique;

    public SuiviComptable(ConnecteurComptableRepository connecteurs, Horloge horloge, PolitiqueResilience politique) {
        this.connecteurs = connecteurs;
        this.horloge = horloge;
        this.politique = politique;
    }

    public PolitiqueResilience politique() {
        return politique;
    }

    /**
     * Exécute l'appel si le disjoncteur est fermé et tient la santé.
     *
     * @throws EchangeEchoue si le disjoncteur est ouvert (rien n'est appelé) ou si l'appel échoue (santé notée)
     */
    public <T> T executer(ConnecteurComptable connecteur, Supplier<T> appel) {
        Instant debut = horloge.maintenant();
        SanteConnecteur sante = connecteurs.sante(connecteur.locataire());
        if (sante.estOuvert(debut)) {
            throw new EchangeEchoue(EchangeEchoue.DISJONCTEUR);
        }
        try {
            T resultat = appel.get();
            connecteurs.noterSante(connecteur.locataire(), sante.apresSucces(debut));
            return resultat;
        } catch (EchangeEchoue echec) {
            connecteurs.noterSante(connecteur.locataire(), sante.apresEchec(new SanteConnecteur.Echec(debut, echec.code()), politique));
            throw echec;
        }
    }
}
