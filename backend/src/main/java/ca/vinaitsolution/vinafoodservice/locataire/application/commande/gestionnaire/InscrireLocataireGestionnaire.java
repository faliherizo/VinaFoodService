package ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.InscrireLocataireCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.TransactionPlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Locataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.evenement.LocataireInscrit;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.LocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.FuseauHoraire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.LanguesActives;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.NomLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.ProfilLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.SujetAdministrateur;

import java.util.Optional;

/**
 * Inscrit un tenant actif (MT-01, CA-1, CA-2, CA-6) ; tous les champs fautifs sont rapportés en une fois. L'inscription et ce que les
 * modules préparent à l'annonce {@link LocataireInscrit} (gabarit de référentiels, VF-00b) forment une seule unité de travail.
 */
public class InscrireLocataireGestionnaire {

    private final LocataireRepository locataires;
    private final GenerateurIdentifiant generateur;
    private final Services services;

    /** Unité de travail et annonce aux modules. */
    public record Services(TransactionPlateforme transaction, PublicateurEvenements publicateur) {
    }

    public InscrireLocataireGestionnaire(LocataireRepository locataires, GenerateurIdentifiant generateur, Services services) {
        this.locataires = locataires;
        this.generateur = generateur;
        this.services = services;
    }

    public LocataireId traiter(InscrireLocataireCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeLocataire> code = erreurs.champ(() -> new CodeLocataire(commande.code()));
        Optional<NomLocataire> nom = erreurs.champ(() -> new NomLocataire(commande.nom()));
        Optional<LanguesActives> langues = erreurs.champ(() -> new LanguesActives(commande.languesActives()));
        Optional<FuseauHoraire> fuseau = erreurs.champ(() -> new FuseauHoraire(commande.fuseauHoraire()));
        Optional<SujetAdministrateur> administrateur = erreurs.champ(
                () -> new SujetAdministrateur(commande.administrateurInitial()));
        erreurs.verifier();
        Locataire locataire = Locataire.inscrire(new LocataireId(generateur.nouveau()),
                new ProfilLocataire(code.orElseThrow(), nom.orElseThrow(), langues.orElseThrow(), fuseau.orElseThrow()),
                administrateur.orElseThrow());
        return services.transaction().executer(() -> {
            locataires.ajouter(locataire);
            services.publicateur().publier(new LocataireInscrit(locataire.id()));
            return locataire.id();
        });
    }
}
