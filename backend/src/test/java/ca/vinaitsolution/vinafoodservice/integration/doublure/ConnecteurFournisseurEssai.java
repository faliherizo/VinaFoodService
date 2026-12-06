package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurFournisseur;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixTireeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PrixTireVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Stratégie d'échange d'essai (VF-28) : réseau simulé, échec programmable par un code, appels comptés. */
public class ConnecteurFournisseurEssai implements ConnecteurFournisseur {

    public static final ListePrixTireeVue LISTE = new ListePrixTireeVue(LocalDate.of(2026, 12, 8),
            List.of(new PrixTireVue("DN-44120", "52.40"), new PrixTireVue("DN-20410", "23.15")));

    private final CodeProtocole protocole;
    private final boolean exigeAdresse;
    private Optional<String> echec = Optional.empty();
    private final List<String> appels = new ArrayList<>();

    public ConnecteurFournisseurEssai(String protocole, boolean exigeAdresse) {
        this.protocole = new CodeProtocole(protocole);
        this.exigeAdresse = exigeAdresse;
    }

    /** Les appels suivants échouent avec ce code ; vide : ils réussissent. */
    public void echouer(Optional<String> code) {
        this.echec = code;
    }

    public List<String> appels() {
        return List.copyOf(appels);
    }

    @Override
    public CodeProtocole protocole() {
        return protocole;
    }

    @Override
    public boolean exigeAdresse() {
        return exigeAdresse;
    }

    @Override
    public ListePrixTireeVue tirerPrix(Connecteur connecteur) {
        appeler("prix");
        return LISTE;
    }

    @Override
    public void envoyerBon(Connecteur connecteur, EnvoiBon envoi) {
        appeler("bon " + envoi.destination().numeroCommande());
    }

    @Override
    public void tester(Connecteur connecteur) {
        appeler("test");
    }

    private void appeler(String appel) {
        appels.add(appel);
        if (echec.isPresent()) {
            throw new EchangeEchoue(echec.get());
        }
    }
}
