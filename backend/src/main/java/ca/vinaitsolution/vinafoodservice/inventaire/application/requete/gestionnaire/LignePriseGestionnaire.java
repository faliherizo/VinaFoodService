package ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.LignePriseRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LignesDePrise;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LignePriseVue;

import java.util.Optional;

/** Une ligne d'une prise, présentée comme dans la liste (EF-32) ; vide si la denrée n'est pas dans la prise. */
public class LignePriseGestionnaire {

    private final LignesDePrise lignes;

    public LignePriseGestionnaire(LignesDePrise lignes) {
        this.lignes = lignes;
    }

    /** @throws ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseIntrouvable hors du tenant ou de la portée */
    public Optional<LignePriseVue> traiter(LignePriseRequete requete) {
        return lignes.lignes(requete.locataire(), requete.prise(), requete.denree()::equals).stream().findFirst();
    }
}
