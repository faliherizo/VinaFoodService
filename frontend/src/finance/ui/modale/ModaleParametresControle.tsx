import { type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useParametresControle, useRemplacerParametresControle } from "../../application/cas-utilisation/useControlePrix";
import { REPONSES_DEMANDES, type ParametresControle, type ReponseDemandes } from "../../domaine/modele/ControlePrix";
import { ErreursRestantes } from "../composant/ErreurDeChamp";

const CHAMPS = ["tolerancePourcentage", "toleranceMontant", "seuilDoubleControle"] as const;
const CHAMPS_ERREURS: readonly string[] = [...CHAMPS, "reponseDemandes"];

/** Choix enregistré, ou le défaut si la valeur soumise n'est pas connue. */
function reponseDemandesDe(formulaire: FormData): ReponseDemandes {
  const valeur = valeurDuChamp(formulaire, "reponseDemandes");
  return REPONSES_DEMANDES.find((choix) => choix === valeur) ?? "LES_DEUX";
}

/** Tolérances et seuil sur la version lue ; un seuil vide : aucun double contrôle. */
function FormulaireParametres({ parametres, onFermer }: { readonly parametres: ParametresControle; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const remplacement = useRemplacerParametresControle();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    remplacement.mutate({ saisie: { tolerancePourcentage: valeurDuChamp(formulaire, "tolerancePourcentage"),
      toleranceMontant: valeurDuChamp(formulaire, "toleranceMontant"), seuilDoubleControle: valeurDuChamp(formulaire, "seuilDoubleControle"),
      reponseDemandes: reponseDemandesDe(formulaire) },
    version: parametres.version }, { onSuccess: onFermer });
  };
  const initiales = { tolerancePourcentage: String(parametres.tolerancePourcentage), toleranceMontant: String(parametres.toleranceMontant),
    seuilDoubleControle: parametres.seuilDoubleControle === null ? "" : String(parametres.seuilDoubleControle) };
  return (
    <form onSubmit={enregistrer} noValidate>
      {CHAMPS.map((champ) => (
        <ChampFormulaire key={champ} libelle={t(`controlePrix.parametres.${champ}`)} nom={champ} erreur={remplacement.error}
          aide={t(`controlePrix.parametres.aide.${champ}`)} valeurInitiale={initiales[champ]} />
      ))}
      <ChampSelection libelle={t("controlePrix.parametres.reponseDemandes")} nom="reponseDemandes" erreur={remplacement.error}
        aide={t("controlePrix.parametres.aide.reponseDemandes")} valeurInitiale={parametres.reponseDemandes}
        options={REPONSES_DEMANDES.map((valeur) => ({ valeur, libelle: t(`controlePrix.reponseDemandes.${valeur}`) }))} />
      <ErreursRestantes erreur={remplacement.error} champs={(champ) => CHAMPS_ERREURS.includes(champ)} />
      <div className="actions">
        <button type="submit" disabled={remplacement.isPending}>{t("controlePrix.parametres.enregistrer")}</button>
      </div>
    </form>
  );
}

/** Tolérances d'écart, seuil de double contrôle et qui répond aux demandes émises (`finance.parametrer`). */
export function ModaleParametresControle({ onFermer }: { readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const parametres = useParametresControle();
  return (
    <ModaleDialogue titre={t("controlePrix.parametres.titre")} onFermer={onFermer}>
      {parametres.isPending && <p role="status">{t("commun.chargement")}</p>}
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {parametres.data !== undefined && <FormulaireParametres parametres={parametres.data} onFermer={onFermer} />}
    </ModaleDialogue>
  );
}
