package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ConfigurerAnnuaireCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CertificatAutorite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UrlAnnuaire;

import java.util.Optional;
import java.util.function.Function;

/**
 * L'administrateur configure l'annuaire de l'organisme (DV-4.3, ADR 0045), sur la version lue (ADR 0040) ; toutes les erreurs de
 * saisie sont rapportées en une fois, chacune sur son champ ; {@code ldap://} est refusé. Rend la nouvelle version. Journalisé (MT-05).
 */
public class ConfigurerAnnuaireGestionnaire {

    public static final String OBLIGATOIRE = "identite.annuaire.champ-obligatoire";

    private final ParametresAnnuaireRepository parametres;
    private final Horloge horloge;

    public ConfigurerAnnuaireGestionnaire(ParametresAnnuaireRepository parametres, Horloge horloge) {
        this.parametres = parametres;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "identite.annuaire.configurer")
    public VersionAgregat traiter(ConfigurerAnnuaireCommande commande) {
        ParametresAnnuaire.Configuration configuration = configuration(commande.champs());
        ParametresAnnuaire courants = parametres.charger(commande.locataire());
        courants.configurer(configuration, commande.estActif(),
                new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return courants.revision().version();
    }

    private static ParametresAnnuaire.Configuration configuration(ConfigurerAnnuaireCommande.Champs champs) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<UrlAnnuaire> url = lire(erreurs, UrlAnnuaire.CHAMP, champs.url(), UrlAnnuaire::lire);
        Optional<NomDistinctif> personnes = lire(erreurs, "baseRecherche", champs.baseRecherche(),
                texte -> NomDistinctif.lire("baseRecherche", texte));
        Optional<AttributAnnuaire> attribut = lire(erreurs, AttributAnnuaire.CHAMP, champs.attributIdentifiant(), AttributAnnuaire::new);
        Optional<NomDistinctif> groupes = lire(erreurs, "baseGroupes", champs.baseGroupes(),
                texte -> NomDistinctif.lire("baseGroupes", texte));
        Optional<NomDistinctif> service = lire(erreurs, "compteService", champs.compteService(),
                texte -> NomDistinctif.lire("compteService", texte));
        Optional<CertificatAutorite> autorite = lire(erreurs, CertificatAutorite.CHAMP, champs.certificatAutorite(),
                CertificatAutorite::lire);
        erreurs.verifier();
        return new ParametresAnnuaire.Configuration(url.orElseThrow(),
                new ParametresAnnuaire.Recherche(personnes.orElseThrow(), attribut.orElseThrow(), groupes.orElseThrow()),
                service.orElseThrow(), autorite.orElseThrow());
    }

    private static <T> Optional<T> lire(ErreursValidation erreurs, String champ, String texte, Function<String, T> lecture) {
        if (texte == null || texte.isBlank()) {
            erreurs.ajouter(champ, OBLIGATOIRE);
            return Optional.empty();
        }
        return erreurs.champ(() -> lecture.apply(texte));
    }
}
