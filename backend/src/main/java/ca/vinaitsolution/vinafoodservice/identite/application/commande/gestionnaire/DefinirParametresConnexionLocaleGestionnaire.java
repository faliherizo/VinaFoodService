package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirParametresConnexionLocaleCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresConnexionLocaleRepository;

/** Règle la connexion locale du tenant (EF-30, ADR 0039) ; effet dès la tentative de connexion suivante. */
public class DefinirParametresConnexionLocaleGestionnaire {

    private final ParametresConnexionLocaleRepository parametres;

    public DefinirParametresConnexionLocaleGestionnaire(ParametresConnexionLocaleRepository parametres) {
        this.parametres = parametres;
    }

    @ModificationConfiguration(domaine = "identite.connexion-locale.definir")
    public void traiter(DefinirParametresConnexionLocaleCommande commande) {
        parametres.enregistrer(new ParametresConnexionLocale(commande.locataire(), commande.estActive(), commande.essaisMaximum(),
                commande.verrouillageMinutes(), commande.validiteLienMinutes(), commande.longueurMinimale()));
    }
}
