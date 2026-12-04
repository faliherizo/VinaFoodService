package ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.DeclarerFacteurCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.VerificationsPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.FacteurPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.PlafondFacteursAtteint;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.FacteurRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.DescriptionFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EffetPourcentage;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NatureFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PeriodeFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PermissionPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeFacteurId;

import java.util.Optional;

/** Déclare un facteur de prévision sur un site (VF-16, CA-3) ; toutes les erreurs sont rendues ensemble, par champ. */
public class DeclarerFacteurGestionnaire {

    static final String SITE_INCONNU = "prevision.facteur.site-inconnu";
    static final String TYPE_INCONNU = "prevision.facteur.type-inconnu";
    static final String DU_REQUIS = "prevision.facteur.du-requis";
    static final String AU_REQUIS = "prevision.facteur.au-requis";

    private final FacteurRepository facteurs;
    private final VerificationsPrevision verifications;
    private final GenerateurIdentifiant generateur;

    public DeclarerFacteurGestionnaire(FacteurRepository facteurs, VerificationsPrevision verifications,
                                       GenerateurIdentifiant generateur) {
        this.facteurs = facteurs;
        this.verifications = verifications;
        this.generateur = generateur;
    }

    public FacteurId traiter(DeclarerFacteurCommande commande) {
        DeclarerFacteurCommande.Declaration declaration = commande.declaration();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SiteId> site = verifications.siteAccessible(commande.locataire(), declaration.siteId(), PermissionPrevision.ECRIRE);
        if (site.isEmpty()) {
            erreurs.ajouter("siteId", SITE_INCONNU);
        }
        Optional<FacteurPrevision.Nature> nature = nature(commande, erreurs);
        Optional<PeriodeFacteur> periode = periode(declaration, erreurs);
        Optional<EffetPourcentage> effet = erreurs.champ(() -> new EffetPourcentage(declaration.effetPourcentage()));
        Optional<DescriptionFacteur> description = erreurs.champ(() -> new DescriptionFacteur(declaration.description()));
        erreurs.verifier();
        if (facteurs.compter(commande.locataire()) >= FacteurRepository.LIMITE) {
            throw new PlafondFacteursAtteint();
        }
        FacteurPrevision facteur = new FacteurPrevision(new FacteurId(generateur.nouveau()), commande.locataire(),
                new FacteurPrevision.Portee(site.orElseThrow(), periode.orElseThrow()), nature.orElseThrow(), effet.orElseThrow(),
                description.orElseThrow());
        facteurs.ajouter(facteur);
        return facteur.id();
    }

    /** La nature, puis le type en vigueur dans le catalogue que le tenant a désigné pour cette nature. */
    private Optional<FacteurPrevision.Nature> nature(DeclarerFacteurCommande commande, ErreursValidation erreurs) {
        DeclarerFacteurCommande.Type type = commande.declaration().type();
        Optional<NatureFacteur> nature = erreurs.champ(() -> NatureFacteur.depuis(type.nature()));
        if (nature.isPresent()
                && !verifications.estEnVigueur(commande.locataire(), TypesPrevision.ROLES_DES_NATURES.get(nature.get()), type.typeId())) {
            erreurs.ajouter("typeId", TYPE_INCONNU);
            return Optional.empty();
        }
        return nature.map(trouvee -> new FacteurPrevision.Nature(trouvee, new TypeFacteurId(type.typeId().orElseThrow())));
    }

    private static Optional<PeriodeFacteur> periode(DeclarerFacteurCommande.Declaration declaration, ErreursValidation erreurs) {
        if (declaration.du().isEmpty()) {
            erreurs.ajouter("du", DU_REQUIS);
        }
        if (declaration.au().isEmpty()) {
            erreurs.ajouter("au", AU_REQUIS);
        }
        if (declaration.du().isEmpty() || declaration.au().isEmpty()) {
            return Optional.empty();
        }
        return erreurs.champ(() -> new PeriodeFacteur(declaration.du().get(), declaration.au().get()));
    }
}
