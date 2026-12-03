package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.AttribuerRoleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.validator.AttribuerRoleValidator;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Attribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributionId;

/** Attribue un rôle pour tout le tenant ou une installation (MT-07, CA-2, CA-5) ; effet à la requête suivante. */
public class AttribuerRoleGestionnaire {

    private final AttribuerRoleValidator validator;
    private final AttributionRepository attributions;
    private final GenerateurIdentifiant generateur;

    public AttribuerRoleGestionnaire(AttribuerRoleValidator validator, AttributionRepository attributions,
                                     GenerateurIdentifiant generateur) {
        this.validator = validator;
        this.attributions = attributions;
        this.generateur = generateur;
    }

    @ModificationConfiguration(domaine = "identite.attribution.attribuer")
    public AttributionId traiter(AttribuerRoleCommande commande) {
        AttribuerRoleValidator.AttributionValidee valide = validator.valider(commande);
        Attribution attribution = valide.utilisateur().attribuer(new AttributionId(generateur.nouveau()), valide.role(),
                valide.portee());
        attributions.ajouter(attribution);
        return attribution.id();
    }
}
