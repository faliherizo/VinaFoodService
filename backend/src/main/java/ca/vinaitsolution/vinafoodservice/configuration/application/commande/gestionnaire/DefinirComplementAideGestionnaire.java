package ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.DefinirComplementAideCommande;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ComplementAide;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.TropDeComplementsAide;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ComplementAideRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.BlocAide;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.CleEcran;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Définit le complément d'aide d'un écran (MT-11, règles 4 à 6) : blocs typés, liens sûrs, fr-CA requis ; création ou remplacement,
 * journalisé comme configuration (ADR 0013). Une clé qu'aucun écran n'emploie est admise : le complément y reste sans effet ; au plus
 * {@link ComplementAideRepository#MAXIMUM} écrans par tenant.
 */
public class DefinirComplementAideGestionnaire {

    static final String TYPE_INCONNU = "configuration.aide.type-inconnu";

    private final ComplementAideRepository complements;

    public DefinirComplementAideGestionnaire(ComplementAideRepository complements) {
        this.complements = complements;
    }

    @ModificationConfiguration(domaine = "configuration.aide.definir")
    public void traiter(DefinirComplementAideCommande commande) {
        CleEcran cle = new CleEcran(commande.cle());
        List<ErreurChamp> erreurs = new ArrayList<>();
        Map<String, List<BlocAide>> blocs = new LinkedHashMap<>();
        commande.blocs().forEach((langue, saisies) -> blocs.put(langue, blocs(langue, saisies, erreurs)));
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        ComplementAide complement = new ComplementAide(commande.locataire(), cle, blocs);
        exigerUnePlace(complement);
        complements.enregistrer(complement);
    }

    /** Un nouvel écran n'est admis que sous la borne du tenant (OWASP API4) ; un remplacement l'est toujours. */
    private void exigerUnePlace(ComplementAide complement) {
        if (complements.charger(complement.locataire(), complement.cle()).isEmpty()
                && complements.nombre(complement.locataire()) >= ComplementAideRepository.MAXIMUM) {
            throw new TropDeComplementsAide();
        }
    }

    private static List<BlocAide> blocs(String langue, List<DefinirComplementAideCommande.SaisieBloc> saisies, List<ErreurChamp> erreurs) {
        List<BlocAide> blocs = new ArrayList<>();
        for (int rang = 0; rang < saisies.size(); rang++) {
            DefinirComplementAideCommande.SaisieBloc saisie = saisies.get(rang);
            String type = saisie.type().orElse("");
            if (BlocAide.PARAGRAPHE.equals(type)) {
                blocs.add(new BlocAide.Paragraphe(saisie.texte().orElse("")));
            } else if (BlocAide.LIEN.equals(type)) {
                blocs.add(new BlocAide.Lien(saisie.libelle().orElse(""), saisie.adresse().orElse("")));
            } else {
                erreurs.add(new ErreurChamp("blocs." + langue + "[" + rang + "].type", TYPE_INCONNU));
            }
        }
        return blocs;
    }
}
