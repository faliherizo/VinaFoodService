import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCorrigerPerte } from "../../application/cas-utilisation/useProduction";
import type { CorrectionPerte, Perte, ReferencesProduction } from "../../domaine/modele/Production";
import { enVigueur, libelleReference } from "../../domaine/regle/production";
import { ConfirmationDepassement } from "../composant/ConfirmationDepassement";
import { attendConfirmation } from "../composant/FormulairePerte";

interface Proprietes {
  readonly perte: Perte;
  readonly references: ReferencesProduction;
  readonly onFermer: () => void;
}

/**
 * Correction d'une perte (historique en ajout seul) : une nouvelle écriture motivée remplace la précédente, qui reste conservée ;
 * une quantité nulle annule la perte.
 */
export function ModaleCorrectionPerte({ perte, references, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const correction = useCorrigerPerte();
  const [soumise, setSoumise] = useState<CorrectionPerte | null>(null);
  const envoyer = (saisie: CorrectionPerte) => {
    setSoumise(saisie);
    correction.mutate(saisie, { onSuccess: onFermer });
  };
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    envoyer({ perteId: perte.id, quantite: valeurDuChamp(donnees, "quantite"), categorieId: valeurDuChamp(donnees, "categorieId"),
      causeId: valeurDuChamp(donnees, "causeId"), motif: valeurDuChamp(donnees, "motif"), confirmerDepassement: false });
  };
  const options = (cle: "categoriesPerte" | "causesPerte") => enVigueur(references[cle])
    .map((valeur) => ({ valeur: valeur.id, libelle: libelleReference(references[cle], valeur.id, i18n.language) }));
  return (
    <ModaleDialogue titre={t("production.correction.titre", { objet: perte.objet.nom })} onFermer={onFermer}>
      <p>{t("production.correction.explication", { quantite: formaterNombre(perte.quantite, i18n.language) })}</p>
      {correction.isError && !attendConfirmation(correction.error) && <AlerteErreur erreur={correction.error} />}
      {soumise !== null && attendConfirmation(correction.error) && (
        <ConfirmationDepassement produite={null} enCours={correction.isPending} onRevenir={() => correction.reset()}
          onConfirmer={() => envoyer({ ...soumise, confirmerDepassement: true })} />
      )}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("production.correction.quantite")} nom="quantite" valeurInitiale={String(perte.quantite)}
          erreur={correction.error} aide={t("production.correction.aideQuantite")} />
        <ChampSelection libelle={t("production.perte.categorie")} nom="categorieId" options={options("categoriesPerte")}
          valeurInitiale={perte.categorieId} erreur={correction.error} />
        <ChampSelection libelle={t("production.perte.cause")} nom="causeId" options={options("causesPerte")}
          valeurInitiale={perte.causeId} erreur={correction.error} />
        <ChampFormulaire libelle={t("production.correction.motif")} nom="motif" erreur={correction.error} />
        <button type="submit" disabled={correction.isPending}>{t("production.correction.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
