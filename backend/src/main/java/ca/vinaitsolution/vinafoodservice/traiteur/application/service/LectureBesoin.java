package ca.vinaitsolution.vinafoodservice.traiteur.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.AvisSaisiCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.BesoinSaisiCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ReferencesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.SiteTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ParametresTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ParametresTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CourrielAvis;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DelaiMinimal;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Moment;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TexteBorne;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TypeTraiteurId;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Valide le besoin saisi par le résident et rapporte toutes ses erreurs ensemble, par champ : type de service en vigueur du
 * catalogue désigné, jour et heure, délai minimal du tenant à l'heure du site, nombre de personnes et textes bornés ; et l'adresse
 * d'avis consentie, si le tenant a activé le canal (ADR 0171).
 */
public record LectureBesoin(ReferencesTraiteur references, ParametresTraiteurRepository parametres, Horloge horloge) {

    static final String TYPE_INCONNU = "traiteur.demande.type-inconnu";
    static final String DATE_REQUISE = "traiteur.demande.date-requise";
    static final String HEURE_REQUISE = "traiteur.demande.heure-requise";
    static final String DELAI_INSUFFISANT = "traiteur.demande.delai-insuffisant";

    public LectureBesoin {
        Objects.requireNonNull(references, "references");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(horloge, "horloge");
    }

    /**
     * Le besoin, si la saisie est valide ; les erreurs sont ajoutées à {@code erreurs}. Sans site (inconnu ou hors portée), le délai
     * ne se vérifie pas : l'erreur du site suffit.
     */
    public Optional<Besoin> lire(LocataireId locataire, BesoinSaisiCommande saisi, Optional<SiteTraiteurVue> site,
                                 ErreursValidation erreurs) {
        Optional<TypeTraiteurId> type = type(locataire, saisi.typeTraiteurId(), erreurs);
        Optional<Moment> moment = moment(locataire, saisi.moment(), site, erreurs);
        Optional<Integer> personnes = erreurs.champ(() -> Besoin.personnes(saisi.personnes()));
        Optional<TexteBorne> lieu = erreurs.champ(() -> TexteBorne.exiger(saisi.textes().lieu(), Besoin.LIEU));
        Optional<Optional<TexteBorne>> restrictions = erreurs.champ(() -> TexteBorne.facultatif(saisi.textes().restrictions(),
                Besoin.RESTRICTIONS));
        Optional<Optional<TexteBorne>> remarques = erreurs.champ(() -> TexteBorne.facultatif(saisi.textes().remarques(),
                Besoin.REMARQUES));
        if (type.isEmpty() || moment.isEmpty() || personnes.isEmpty() || lieu.isEmpty() || restrictions.isEmpty()
                || remarques.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Besoin(type.get(), moment.get(), personnes.get(), lieu.get(), restrictions.get(), remarques.get()));
    }

    /** Délai minimal du tenant, ou celui par défaut. */
    public DelaiMinimal delai(LocataireId locataire) {
        return parametres(locataire).delai();
    }

    /**
     * L'adresse d'avis (vide si aucune n'est saisie), si la saisie est valide ; sinon vide, l'erreur étant ajoutée à {@code erreurs}.
     */
    public Optional<Optional<CourrielAvis>> avis(LocataireId locataire, AvisSaisiCommande saisi, ErreursValidation erreurs) {
        return erreurs.champ(() -> CourrielAvis.consentie(saisi.courriel(), saisi.consentement(),
                parametres(locataire).estAvisCourrielActif()));
    }

    private ParametresTraiteur parametres(LocataireId locataire) {
        return parametres.charger(locataire).orElseGet(() -> ParametresTraiteur.parDefaut(locataire));
    }

    private Optional<TypeTraiteurId> type(LocataireId locataire, Optional<UUID> saisi, ErreursValidation erreurs) {
        boolean enVigueur = saisi.isPresent() && references.valeurs(locataire, ReferencesTraiteur.ROLE_TYPES).orElseGet(List::of)
                .stream().anyMatch(valeur -> valeur.id().equals(saisi.get()) && valeur.estEnVigueur());
        if (!enVigueur) {
            erreurs.ajouter("typeTraiteurId", TYPE_INCONNU);
            return Optional.empty();
        }
        return saisi.map(TypeTraiteurId::new);
    }

    private Optional<Moment> moment(LocataireId locataire, BesoinSaisiCommande.Moment saisi, Optional<SiteTraiteurVue> site,
                                    ErreursValidation erreurs) {
        if (saisi.date().isEmpty()) {
            erreurs.ajouter("date", DATE_REQUISE);
        }
        if (saisi.heure().isEmpty()) {
            erreurs.ajouter("heure", HEURE_REQUISE);
        }
        if (saisi.date().isEmpty() || saisi.heure().isEmpty()) {
            return Optional.empty();
        }
        Moment moment = new Moment(saisi.date().get(), saisi.heure().get());
        if (site.isPresent() && !moment.respecte(delai(locataire), horloge.maintenant(), site.get().fuseau())) {
            erreurs.ajouter("date", DELAI_INSUFFISANT);
            return Optional.empty();
        }
        return Optional.of(moment);
    }
}
