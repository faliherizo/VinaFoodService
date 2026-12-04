package ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.CreerPartenaireCommande;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.PartenaireRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CodeStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NaturePartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NumeroExterne;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;

import java.util.Optional;

/** Inscrit une organisation partenaire (VF-01b, CA-1) ; toutes les erreurs de champ sont rendues ensemble. */
public class CreerPartenaireGestionnaire {

    private final PartenaireRepository partenaires;
    private final GenerateurIdentifiant generateur;

    public CreerPartenaireGestionnaire(PartenaireRepository partenaires, GenerateurIdentifiant generateur) {
        this.partenaires = partenaires;
        this.generateur = generateur;
    }

    @ModificationConfiguration(domaine = "organisation.partenaire.creer")
    public PartenaireId traiter(CreerPartenaireCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeStructure> code = erreurs.champ(() -> new CodeStructure(commande.code()));
        Optional<NomStructure> nom = erreurs.champ(() -> new NomStructure(commande.nom()));
        Optional<NaturePartenaire> nature = erreurs.champ(() -> NaturePartenaire.lire(commande.nature()));
        Optional<NumeroExterne> numero = commande.numeroExterne().flatMap(texte -> erreurs.champ(() -> new NumeroExterne(texte)));
        erreurs.verifier();
        OrganisationPartenaire partenaire = new OrganisationPartenaire(new PartenaireId(generateur.nouveau()), commande.locataire(),
                nature.orElseThrow(), new Description(code.orElseThrow(), nom.orElseThrow()), numero);
        partenaires.ajouter(partenaire);
        return partenaire.id();
    }
}
