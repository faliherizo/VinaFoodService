package ca.vinaitsolution.vinafoodservice.synchronisation.api.mappeur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsHorsLigne;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.MotifRetourVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ComptesHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.AnnonceAvisPaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.ArticlePaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.CompteSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.ConflitSynchronisationReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.ConstatSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.LignePrisePaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.LotSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.LotSynchronisationReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.MotifRetourPaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.OperationSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.PaquetSiteReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.PrisePaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.ReceptionPaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.ResultatSynchronisationReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.SitePaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.ValiditePaquetReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.SynchroniserLotCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.PaquetSiteVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.ResultatOperationVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.TypeOperation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Traduction de la synchronisation : le lot reçu est validé à la frontière (structure, type et contenu de chaque saisie) avant
 * d'être rejoué ; les valeurs métier (quantités, motifs, portée) sont validées par la commande du module cible.
 */
public final class SynchronisationMappeur {

    public static final String LOT_VIDE = "synchronisation.lot.vide";
    public static final String LOT_TROP_GRAND = "synchronisation.lot.trop-grand";
    public static final String CLE_REQUISE = "synchronisation.operation.cle-requise";
    public static final String SAISIE_REQUISE = "synchronisation.operation.saisie-requise";
    public static final String TYPE_INVALIDE = "synchronisation.operation.type-invalide";
    public static final String REFERENCE_REQUISE = "synchronisation.operation.reference-requise";
    public static final String VERSION_INVALIDE = "synchronisation.operation.version-invalide";
    private static final String OPERATIONS = "operations";

    private SynchronisationMappeur() {
    }

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur chaque champ refusé */
    public static SynchroniserLotCommande commande(LocataireId locataire, LotSynchronisationDemande demande, Acteur auteur) {
        ErreursValidation erreurs = new ErreursValidation();
        List<OperationSynchronisationDemande> recues = Optional.ofNullable(demande).map(LotSynchronisationDemande::operations)
                .orElse(List.of());
        if (recues.isEmpty()) {
            erreurs.ajouter(OPERATIONS, LOT_VIDE);
        } else if (recues.size() > SynchroniserLotCommande.OPERATIONS_MAX) {
            erreurs.ajouter(OPERATIONS, LOT_TROP_GRAND);
        }
        erreurs.verifier();
        List<SynchroniserLotCommande.OperationSaisie> operations = new ArrayList<>();
        for (int rang = 0; rang < recues.size(); rang++) {
            operation(recues.get(rang), OPERATIONS + "[" + rang + "]", erreurs).ifPresent(operations::add);
        }
        erreurs.verifier();
        return new SynchroniserLotCommande(locataire, operations, auteur);
    }

    private static Optional<SynchroniserLotCommande.OperationSaisie> operation(OperationSynchronisationDemande recue, String champ,
                                                                                ErreursValidation erreurs) {
        if (recue == null) {
            erreurs.ajouter(champ, TYPE_INVALIDE);
            return Optional.empty();
        }
        if (recue.operationId() == null) {
            erreurs.ajouter(champ + ".operationId", CLE_REQUISE);
        }
        if (recue.saisieLe() == null) {
            erreurs.ajouter(champ + ".saisieLe", SAISIE_REQUISE);
        }
        Optional<SynchroniserLotCommande.Charge> charge = charge(recue, champ, erreurs);
        if (recue.operationId() == null || recue.saisieLe() == null || charge.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new SynchroniserLotCommande.OperationSaisie(new OperationId(recue.operationId()), recue.saisieLe(),
                charge.get()));
    }

    private static Optional<SynchroniserLotCommande.Charge> charge(OperationSynchronisationDemande recue, String champ,
                                                                    ErreursValidation erreurs) {
        Optional<TypeOperation> type = Arrays.stream(TypeOperation.values()).filter(connu -> connu.name().equals(recue.type()))
                .findFirst();
        if (type.isEmpty()) {
            erreurs.ajouter(champ + ".type", TYPE_INVALIDE);
            return Optional.empty();
        }
        return switch (type.get()) {
            case CONSTAT_RECEPTION -> constat(recue.constat(), champ + ".constat", erreurs);
            case COMPTE_INVENTAIRE -> compte(recue.compte(), champ + ".compte", erreurs);
            case PRODUCTION_REPAS -> RegistresSynchronisationMappeur.production(recue.production(), champ + ".production", erreurs);
            case SURPLUS_REPAS -> RegistresSynchronisationMappeur.surplus(recue.surplus(), champ + ".surplus", erreurs);
            case CONGELATION_SURPLUS -> RegistresSynchronisationMappeur.congelation(recue.congelation(), champ + ".congelation", erreurs);
            case SORTIE_CONGELATION -> RegistresSynchronisationMappeur.sortie(recue.sortie(), champ + ".sortie", erreurs);
            case INSCRIPTION_LOT -> RegistresSynchronisationMappeur.lot(recue.lot(), champ + ".lot", erreurs);
        };
    }

    private static Optional<SynchroniserLotCommande.Charge> constat(ConstatSynchronisationDemande constat, String champ,
                                                                     ErreursValidation erreurs) {
        if (constat == null || constat.commandeId() == null || constat.denreeId() == null) {
            erreurs.ajouter(champ, REFERENCE_REQUISE);
            return Optional.empty();
        }
        if (constat.versionLue() == null || constat.versionLue() < 0) {
            erreurs.ajouter(champ + ".versionLue", VERSION_INVALIDE);
            return Optional.empty();
        }
        boolean estConforme = !Boolean.FALSE.equals(constat.estConforme());
        ReceptionsHorsLigne.Retour retour = estConforme ? ReceptionsHorsLigne.Retour.AUCUN : new ReceptionsHorsLigne.Retour(
                Optional.ofNullable(constat.motifRetourId()), Optional.ofNullable(constat.quantiteRetournee()));
        return Optional.of(new SynchroniserLotCommande.ConstatReception(new ReceptionsHorsLigne.Constat(constat.commandeId(),
                constat.denreeId(), constat.versionLue(), new ReceptionsHorsLigne.Saisie(Optional.ofNullable(constat.quantiteLivree()),
                estConforme, retour, Optional.ofNullable(constat.peremptionLe()), Optional.ofNullable(constat.numeroLot())))));
    }

    private static Optional<SynchroniserLotCommande.Charge> compte(CompteSynchronisationDemande compte, String champ,
                                                                    ErreursValidation erreurs) {
        if (compte == null || compte.priseId() == null || compte.denreeId() == null) {
            erreurs.ajouter(champ, REFERENCE_REQUISE);
            return Optional.empty();
        }
        return Optional.of(new SynchroniserLotCommande.CompteInventaire(new ComptesHorsLigne.Compte(compte.priseId(), compte.denreeId(),
                new ComptesHorsLigne.Quantite(Optional.ofNullable(compte.quantite()), Optional.ofNullable(compte.uniteId()),
                        Boolean.TRUE.equals(compte.estConfirme())), Optional.ofNullable(compte.luLe()))));
    }

    public static LotSynchronisationReponse reponse(List<ResultatOperationVue> resultats) {
        return new LotSynchronisationReponse(resultats.stream().map(SynchronisationMappeur::resultat).toList());
    }

    private static ResultatSynchronisationReponse resultat(ResultatOperationVue resultat) {
        return new ResultatSynchronisationReponse(resultat.operationId(), resultat.statut().name(), resultat.code().orElse(null),
                resultat.version().orElse(null), resultat.conflit().map(conflit -> new ConflitSynchronisationReponse(
                        conflit.auteur().orElse(null), conflit.modifieLe())).orElse(null));
    }

    public static PaquetSiteReponse paquet(PaquetSiteVue paquet) {
        PaquetSiteVue.Validite validite = paquet.validite();
        return new PaquetSiteReponse(new SitePaquetReponse(paquet.site().id(), paquet.site().nom()),
                new ValiditePaquetReponse(validite.telechargeLe(), validite.valideJusquau(), validite.dureeHeures()),
                paquet.receptions().stream().map(SynchronisationMappeur::reception).toList(),
                paquet.motifsRetour().stream().map(SynchronisationMappeur::motif).toList(),
                paquet.prise().map(SynchronisationMappeur::prise).orElse(null), RegistresSynchronisationMappeur.lieux(paquet.registres()),
                paquet.registres().production().map(RegistresSynchronisationMappeur::journee).orElse(null),
                paquet.registres().congelation().map(RegistresSynchronisationMappeur::congelation).orElse(null),
                RegistresSynchronisationMappeur.denrees(paquet.registres()).orElse(null));
    }

    private static ReceptionPaquetReponse reception(ReceptionHorsLigneVue reception) {
        return new ReceptionPaquetReponse(reception.commandeId(), reception.numero(), reception.bon().numero(), reception.bon().livreLe(),
                reception.version(), reception.articles().stream().map(article -> new ArticlePaquetReponse(article.denreeId(),
                        article.denreeNom(), article.format(), article.commandee(), article.livree().orElse(null),
                        article.annonce().map(SynchronisationMappeur::annonce).orElse(null))).toList());
    }

    private static AnnonceAvisPaquetReponse annonce(ReceptionHorsLigneVue.AnnonceAvis annonce) {
        return new AnnonceAvisPaquetReponse(annonce.numeroAvis(), annonce.type(), annonce.quantite(), annonce.lot().orElse(null),
                annonce.peremption().orElse(null), annonce.codeSubstitut().orElse(null));
    }

    private static MotifRetourPaquetReponse motif(MotifRetourVue motif) {
        return new MotifRetourPaquetReponse(motif.id(), motif.code(), motif.libelles());
    }

    private static PrisePaquetReponse prise(PriseHorsLigneVue prise) {
        return new PrisePaquetReponse(prise.priseId(), prise.commenceeLe(), prise.lignes().stream().map(ligne ->
                new LignePrisePaquetReponse(ligne.denreeId(), ligne.denreeNom(), ligne.uniteId(), ligne.quantite().orElse(null),
                        ligne.compteeLe().orElse(null))).toList());
    }
}
