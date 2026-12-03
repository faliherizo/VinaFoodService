package ca.vinaitsolution.vinafoodservice.retention.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/**
 * Disposition interdite par une règle (MT-08 c, 422) : famille qui n'en exige pas, approbation par la personne qui l'a demandée,
 * catégorie sans durée d'archivage.
 */
public class DispositionRefusee extends RegleMetierViolee {

    public static final String NON_REQUISE = "retention.disposition.non-requise";
    public static final String MEME_PERSONNE = "retention.disposition.meme-personne";
    public static final String SANS_ARCHIVAGE = "retention.disposition.sans-archivage";

    public DispositionRefusee(String code) {
        super(code);
    }
}
