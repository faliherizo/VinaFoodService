package ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.CreerContingentCommande;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Contingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.PlafondContingentsAtteint;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ContingentRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Effectif;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NomContingent;

import java.util.Optional;

/** Crée un contingent (VF-07a, CA-1) ; l'unicité du nom dans le tenant est garantie par la base. */
public class CreerContingentGestionnaire {

    private final ContingentRepository contingents;
    private final GenerateurIdentifiant generateur;

    public CreerContingentGestionnaire(ContingentRepository contingents, GenerateurIdentifiant generateur) {
        this.contingents = contingents;
        this.generateur = generateur;
    }

    public ContingentId traiter(CreerContingentCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<NomContingent> nom = erreurs.champ(() -> new NomContingent(commande.nom()));
        Optional<Effectif> effectif = erreurs.champ(() -> new Effectif(commande.effectif()));
        erreurs.verifier();
        if (contingents.compterContingents(commande.locataire()) >= ContingentRepository.LIMITE) {
            throw new PlafondContingentsAtteint();
        }
        Contingent contingent = new Contingent(new ContingentId(generateur.nouveau()), commande.locataire(), nom.orElseThrow(),
                effectif.orElseThrow());
        contingents.ajouter(contingent);
        return contingent.id();
    }
}
