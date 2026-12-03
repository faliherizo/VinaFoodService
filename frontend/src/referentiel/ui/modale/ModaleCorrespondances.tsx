import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useCorrespondances } from "../../application/cas-utilisation/useCorrespondances";
import { useCreerCorrespondance } from "../../application/cas-utilisation/useCreerCorrespondance";
import { useValeursEnVigueur } from "../../application/cas-utilisation/useValeursEnVigueur";
import type { Catalogue } from "../../domaine/modele/Catalogue";
import { normaliserCodeMajuscule } from "../../domaine/regle/normaliserCodes";
import { TableauCorrespondances } from "../composant/TableauCorrespondances";

interface Proprietes {
  readonly catalogue: Catalogue;
  readonly onFermer: () => void;
}

/** Liste paginée des correspondances (historique compris) et états de chargement. */
function ListeCorrespondances({ catalogue }: Omit<Proprietes, "onFermer">) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const correspondances = useCorrespondances(catalogue.id, page);
  if (correspondances.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (correspondances.isError) return <AlerteErreur erreur={correspondances.error} />;
  if (correspondances.data.elements.length === 0) return <p>{t("referentiel.correspondances.aucune")}</p>;
  return (
    <>
      <TableauCorrespondances correspondances={correspondances.data.elements} />
      <Pagination page={correspondances.data.page} totalPages={correspondances.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Correspondances d'un catalogue et création d'une correspondance vers une valeur en vigueur (MT-04, CA-4 à CA-6). */
export function ModaleCorrespondances({ catalogue, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const creation = useCreerCorrespondance(catalogue.id);
  const cibles = (useValeursEnVigueur(catalogue.id).data ?? [])
    .map((valeur) => ({ valeur: valeur.id, libelle: `${valeur.code} — ${libelleTraduit(valeur.libelles, i18n.language, valeur.code)}` }));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = evenement.currentTarget;
    const donnees = new FormData(formulaire);
    creation.mutate({
      systemeSource: normaliserCodeMajuscule(valeurDuChamp(donnees, "systemeSource")),
      codeSource: valeurDuChamp(donnees, "codeSource"),
      valeurId: valeurDuChamp(donnees, "valeurId"),
      effetDu: valeurDuChamp(donnees, "effetDu"),
    }, { onSuccess: () => formulaire.reset() });
  };
  return (
    <ModaleDialogue titre={t("referentiel.correspondances.titre", { code: catalogue.code })} onFermer={onFermer}>
      <ListeCorrespondances catalogue={catalogue} />
      <form onSubmit={soumettre} noValidate>
        {creation.isError && <AlerteErreur erreur={creation.error} />}
        <ChampFormulaire libelle={t("referentiel.correspondances.systemeSource")} aide={t("referentiel.correspondances.aideSysteme")}
          nom="systemeSource" erreur={creation.error} />
        <ChampFormulaire libelle={t("referentiel.correspondances.codeSource")} aide={t("referentiel.correspondances.aideCodeSource")}
          nom="codeSource" erreur={creation.error} />
        <ChampSelection libelle={t("referentiel.correspondances.cible")} nom="valeurId" options={cibles}
          optionVide={t("referentiel.correspondances.choisir")} erreur={creation.error} />
        <ChampFormulaire libelle={t("referentiel.champ.effetDu")} aide={t("referentiel.champ.aideEffetDu")} nom="effetDu" type="date"
          erreur={creation.error} />
        <button type="submit" disabled={creation.isPending}>{t("referentiel.correspondances.ajouter")}</button>
      </form>
    </ModaleDialogue>
  );
}
