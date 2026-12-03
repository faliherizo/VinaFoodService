package ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ModifierOffreCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.validator.OffreValidator;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Offre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.OffreIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.OffreRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DefinitionOffre;

/** Modifie une offre ; la composition d'une offre attribuée reste figée (MT-10 b, règle 6). */
public class ModifierOffreGestionnaire {

    private final OffreValidator validator;
    private final OffreRepository offres;

    public ModifierOffreGestionnaire(OffreValidator validator, OffreRepository offres) {
        this.validator = validator;
        this.offres = offres;
    }

    public void traiter(ModifierOffreCommande commande) {
        DefinitionOffre definition = validator.valider(commande.contenu());
        Offre offre = offres.charger(commande.offre()).orElseThrow(OffreIntrouvable::new);
        offre.modifier(definition, offres.estAttribuee(offre.id()));
        offres.mettreAJour(offre);
    }
}
