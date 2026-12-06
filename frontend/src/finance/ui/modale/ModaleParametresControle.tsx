import { type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useParametresControle, useRemplacerParametresControle } from "../../application/cas-utilisation/useControlePrix";
import type { ParametresControle } from "../../domaine/modele/ControlePrix";
import { ErreursRestantes } from "../composant/ErreurDeChamp";

const CHAMPS = ["tolerancePourcentage", "toleranceMontant", "seuilDoubleControle"] as const;

/** Tolérances et seuil sur la version lue ; un seuil vide : aucun double contrôle. */
function FormulaireParametres({ parametres, onFermer }: { readonly parametres: ParametresControle; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const remplacement = useRemplacerParametresControle();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    remplacement.mutate({ saisie: { tolerancePourcentage: valeurDuChamp(formulaire, "tolerancePourcentage"),
      toleranceMontant: valeurDuChamp(formulaire, "toleranceMontant"), seuilDoubleControle: valeurDuChamp(formulaire, "seuilDoubleControle") },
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
      <ErreursRestantes erreur={remplacement.error} champs={(champ) => (CHAMPS as readonly string[]).includes(champ)} />
      <div className="actions">
        <button type="submit" disabled={remplacement.isPending}>{t("controlePrix.parametres.enregistrer")}</button>
      </div>
    </form>
  );
}

/** Tolérances d'écart et seuil de double contrôle du tenant (`finance.parametrer`). */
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
