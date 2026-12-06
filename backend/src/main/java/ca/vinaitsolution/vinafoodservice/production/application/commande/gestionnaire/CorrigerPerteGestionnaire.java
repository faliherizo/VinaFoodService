package ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.commande.CorrigerPerteCommande;
import ca.vinaitsolution.vinafoodservice.production.application.port.ReferencesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.service.VerificationsProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Perte;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.PerteDejaCorrigee;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.PerteIntrouvable;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.PerteRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.CategoriePerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.CausePerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;

import java.util.Optional;

/**
 * Corrige une perte par une nouvelle écriture motivée qui la remplace (registre en ajout seul, EF-46, EF-63) : seule l'écriture en
 * vigueur se corrige ; une perte d'un autre tenant ou d'un site hors de la portée d'écriture est introuvable (404). Une quantité
 * nulle annule la perte ; la correction est réévaluée (dépassement, valeur) et publiée.
 */
public class CorrigerPerteGestionnaire {

    static final String PREFIXE = "production.perte";
    static final String QUANTITE_INVALIDE = PREFIXE + ".quantite-invalide";
    static final String CATEGORIE_INCONNUE = PREFIXE + ".categorie-inconnue";
    static final String CAUSE_INCONNUE = PREFIXE + ".cause-inconnue";
    static final String MOTIF_INVALIDE = PREFIXE + ".motif-invalide";

    private final PerteRepository pertes;
    private final VerificationsProduction verifications;
    private final EnregistrerPerteGestionnaire.Services services;

    public CorrigerPerteGestionnaire(PerteRepository pertes, VerificationsProduction verifications,
                                     EnregistrerPerteGestionnaire.Services services) {
        this.pertes = pertes;
        this.verifications = verifications;
        this.services = services;
    }

    public PerteId traiter(CorrigerPerteCommande commande) {
        LocataireId locataire = commande.locataire();
        Perte corrigee = pertes.parId(locataire, commande.perte())
                .filter(perte -> verifications.estDansLaPortee(perte.constat().site()))
                .orElseThrow(PerteIntrouvable::new);
        if (pertes.estCorrigee(locataire, corrigee.id())) {
            throw new PerteDejaCorrigee();
        }
        Perte.Rectification rectification = rectification(locataire, commande.rectification());
        Perte.Constat constat = new Perte.Constat(corrigee.constat().site(), corrigee.constat().jour(), corrigee.constat().repas(),
                corrigee.constat().objet(), rectification.quantite());
        Perte correction = corrigee.corrigee(new PerteId(services.environnement().generateur().nouveau()), rectification,
                services.evaluation().evaluer(locataire, constat, commande.confirmerDepassement()),
                services.environnement().saisie(commande.auteur()));
        pertes.ajouter(correction);
        services.publication().publier(correction);
        return correction.id();
    }

    private Perte.Rectification rectification(LocataireId locataire, CorrigerPerteCommande.Rectification saisie) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Quantite> quantite = erreurs.champ(() -> Quantite.lire(saisie.quantite(), false, "quantite", QUANTITE_INVALIDE));
        if (!verifications.estEnVigueur(locataire, ReferencesProduction.ROLE_CATEGORIES, saisie.categorieId())) {
            erreurs.ajouter("categorieId", CATEGORIE_INCONNUE);
        }
        if (!verifications.estEnVigueur(locataire, ReferencesProduction.ROLE_CAUSES, saisie.causeId())) {
            erreurs.ajouter("causeId", CAUSE_INCONNUE);
        }
        Optional<Motif> motif = erreurs.champ(() -> Motif.lire(saisie.motif(), "motif", MOTIF_INVALIDE));
        erreurs.verifier();
        return new Perte.Rectification(quantite.orElseThrow(), new CategoriePerteId(saisie.categorieId().orElseThrow()),
                new CausePerteId(saisie.causeId().orElseThrow()), motif.orElseThrow());
    }
}
