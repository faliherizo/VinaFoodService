package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.RenduBonPdf;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.BonCommandeRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LireCommandeRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BonCommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.DocumentBonVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.BonIndisponible;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;

import java.util.Optional;
import java.util.Set;

/**
 * Bon de commande PDF d'une commande visible (EF-37) : produit à la demande depuis la commande envoyée, figée ; rien n'est
 * enregistré. Une commande qui n'est pas encore envoyée n'a pas de bon (409).
 */
public class BonCommandeGestionnaire {

    static final String FRANCAIS = "fr-CA";
    private static final Set<String> LANGUES = Set.of(FRANCAIS, "en-CA");

    private final LireCommandeGestionnaire lecture;
    private final RenduBonPdf rendu;

    public BonCommandeGestionnaire(LireCommandeGestionnaire lecture, RenduBonPdf rendu) {
        this.lecture = lecture;
        this.rendu = rendu;
    }

    public Optional<DocumentBonVue> traiter(BonCommandeRequete requete) {
        Optional<CommandeDetailVue> commande = lecture.traiter(new LireCommandeRequete(requete.locataire(), requete.commande()));
        if (commande.isPresent() && !EtatCommandeFournisseur.ENVOYEE.name().equals(commande.get().etat())) {
            throw new BonIndisponible();
        }
        String langue = LANGUES.contains(requete.langue()) ? requete.langue() : FRANCAIS;
        return commande.map(envoyee -> new DocumentBonVue(envoyee.commande().numero(), rendu.rendre(new BonCommandeVue(envoyee, langue))));
    }
}
