package ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.SaisieTracee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.CompterCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EnvironnementEcriture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.ComptageValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.ComptageValidee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ParametresInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.PriseInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseTerminee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.ParametresInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.PriseInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Comptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Compte d'une denrée à une prise en cours (VF-11, CA-7) : contrôle de cohérence d'un écart au théorique hors seuil (EF-63), relu
 * et écrit sous le verrou du site. La ligne rendue ne révèle le théorique qu'hors du comptage à l'aveugle ou pour un compte à
 * confirmer.
 */
public class CompterGestionnaire {

    private final ContexteInventaire contexte;
    private final ComptageValidation validation;
    private final Depots depots;
    private final EnvironnementEcriture environnement;

    /** Prises et paramètres de l'inventaire. */
    public record Depots(PriseInventaireRepository prises, ParametresInventaireRepository parametres) {

        public Depots {
            Objects.requireNonNull(prises, "prises");
            Objects.requireNonNull(parametres, "parametres");
        }
    }

    public CompterGestionnaire(ContexteInventaire contexte, ComptageValidation validation, Depots depots, EnvironnementEcriture environnement) {
        this.contexte = contexte;
        this.validation = validation;
        this.depots = depots;
        this.environnement = environnement;
    }

    /**
     * @throws PriseIntrouvable  si la prise est inconnue, d'un autre tenant ou d'un site hors de la portée de {@code inventaire.ecrire}
     * @throws ValidationEchouee sur {@code denreeId}, {@code quantite} et {@code uniteId}
     * @throws PriseTerminee     si la prise est terminée
     */
    @SaisieTracee(nature = "inventaire.compte", objet = {"prise", "saisie.denree"}, valeur = "saisie.quantite")
    public void traiter(CompterCommande commande) {
        PriseInventaire prise = depots.prises().charger(commande.locataire(), commande.prise())
                .filter(trouvee -> contexte.autorise(trouvee.entete().site(), PermissionInventaire.ECRIRE))
                .orElseThrow(PriseIntrouvable::new);
        DenreeId denree = commande.saisie().denree();
        ComptageValidee compte = validation.valider(commande.locataire(), commande.saisie(), prise.ligne(denree).isPresent());
        ParametresInventaire parametres = depots.parametres().charger(commande.locataire());
        environnement.serialisation().sousVerrou(commande.locataire(), prise.entete().site(), () -> {
            PriseInventaire courante = depots.prises().charger(commande.locataire(), commande.prise()).orElseThrow(PriseIntrouvable::new);
            BigDecimal theorique = environnement.ecriture().position(commande.locataire(), prise.entete().site(), denree).quantite();
            PriseInventaire comptee = courante.compter(denree, new Ecart(compte.quantite(), theorique), parametres.seuil(),
                    new Comptage(compte.quantite(), commande.saisie().confirme(), commande.auteur(), environnement.horloge().maintenant()));
            depots.prises().enregistrerLigne(comptee, denree);
            return comptee.id();
        });
    }
}
