package ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.DesactiverTypeIdentifiantCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.TypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.TypeIdentifiantIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.TypeIdentifiantRepository;

/** Désactive un type : il n'accepte plus de nouvelles valeurs ; les identifiants déjà enregistrés restent lisibles. */
public class DesactiverTypeIdentifiantGestionnaire {

    private final TypeIdentifiantRepository types;

    public DesactiverTypeIdentifiantGestionnaire(TypeIdentifiantRepository types) {
        this.types = types;
    }

    @ModificationConfiguration(domaine = "referentiel.type-identifiant.desactiver", objet = "type")
    public void traiter(DesactiverTypeIdentifiantCommande commande) {
        TypeIdentifiant type = types.charger(commande.locataire(), commande.type())
                .orElseThrow(TypeIdentifiantIntrouvable::new);
        type.desactiver();
        types.mettreAJour(type);
    }
}
