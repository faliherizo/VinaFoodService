import { type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useParametresFinance, useRemplacerParametresFinance } from "../../application/cas-utilisation/useFinance";
import type { ParametresFinance } from "../../domaine/modele/Finance";
import { ErreursRestantes } from "../composant/ErreurDeChamp";

/** Formulaire du seuil sur la version lue ; vide, aucun transfert n'attend d'approbation. */
function FormulaireSeuil({ parametres, onFermer }: { readonly parametres: ParametresFinance; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const remplacement = useRemplacerParametresFinance();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const seuil = valeurDuChamp(new FormData(evenement.currentTarget), "seuilApprobation");
    remplacement.mutate({ seuil, version: parametres.version }, { onSuccess: onFermer });
  };
  return (
    <form onSubmit={enregistrer} noValidate>
      <ChampFormulaire libelle={t("finance.seuil.montant")} nom="seuilApprobation" aide={t("finance.seuil.aide")} erreur={remplacement.error}
        valeurInitiale={parametres.seuilApprobation === null ? "" : String(parametres.seuilApprobation)} />
      <ErreursRestantes erreur={remplacement.error} champs={(champ) => champ === "seuilApprobation"} />
      <div className="actions">
        <button type="submit" disabled={remplacement.isPending}>{t("finance.seuil.enregistrer")}</button>
      </div>
    </form>
  );
}

/** Seuil d'approbation du tenant (`finance.parametrer`). */
export function ModaleSeuil({ onFermer }: { readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const parametres = useParametresFinance();
  return (
    <ModaleDialogue titre={t("finance.seuil.titre")} onFermer={onFermer}>
      {parametres.isPending && <p role="status">{t("commun.chargement")}</p>}
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {parametres.data !== undefined && <FormulaireSeuil parametres={parametres.data} onFermer={onFermer} />}
    </ModaleDialogue>
  );
}
