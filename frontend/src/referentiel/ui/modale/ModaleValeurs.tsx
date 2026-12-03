import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useCreerValeur } from "../../application/cas-utilisation/useCreerValeur";
import { useValeursCatalogue } from "../../application/cas-utilisation/useValeursCatalogue";
import type { ActionValeur, Catalogue, ValeurCatalogue } from "../../domaine/modele/Catalogue";
import { normaliserCodeMajuscule } from "../../domaine/regle/normaliserCodes";
import { TableauValeurs } from "../composant/TableauValeurs";

interface Proprietes {
  readonly catalogue: Catalogue;
  readonly onAction: (valeur: ValeurCatalogue, action: ActionValeur) => void;
  readonly onFermer: () => void;
}

/** Liste paginée des valeurs (historique compris) et états de chargement. */
function ListeValeurs({ catalogue, onAction }: Omit<Proprietes, "onFermer">) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const valeurs = useValeursCatalogue(catalogue.id, page);
  if (valeurs.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (valeurs.isError) return <AlerteErreur erreur={valeurs.error} />;
  if (valeurs.data.elements.length === 0) return <p>{t("referentiel.valeurs.aucune")}</p>;
  return (
    <>
      <TableauValeurs valeurs={valeurs.data.elements} onAction={onAction} />
      <Pagination page={valeurs.data.page} totalPages={valeurs.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Valeurs d'un catalogue, ajout d'une valeur (MT-04, CA-1 à CA-3) et accès à ses actions (MT-04 bis). */
export function ModaleValeurs({ catalogue, onAction, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const creation = useCreerValeur(catalogue.id);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = evenement.currentTarget;
    const donnees = new FormData(formulaire);
    creation.mutate({
      code: normaliserCodeMajuscule(valeurDuChamp(donnees, "code")),
      libelles: { francais: valeurDuChamp(donnees, "libelles"), anglais: valeurDuChamp(donnees, "libelleAnglais") },
      ordre: valeurDuChamp(donnees, "ordre"),
      effetDu: valeurDuChamp(donnees, "effetDu"),
    }, { onSuccess: () => formulaire.reset() });
  };
  return (
    <ModaleDialogue titre={t("referentiel.valeurs.titre", { code: catalogue.code })} onFermer={onFermer}>
      <ListeValeurs catalogue={catalogue} onAction={onAction} />
      <form onSubmit={soumettre} noValidate>
        {creation.isError && <AlerteErreur erreur={creation.error} />}
        <ChampFormulaire libelle={t("referentiel.champ.code")} aide={t("referentiel.valeurs.aideCode")} nom="code" erreur={creation.error} />
        <ChampFormulaire libelle={t("referentiel.champ.libelleFrancais")} nom="libelles" erreur={creation.error} />
        <ChampFormulaire libelle={t("referentiel.champ.libelleAnglais")} nom="libelleAnglais" erreur={creation.error} />
        <ChampFormulaire libelle={t("referentiel.valeurs.ordre")} aide={t("referentiel.valeurs.aideOrdre")} nom="ordre"
          erreur={creation.error} />
        <ChampFormulaire libelle={t("referentiel.champ.effetDu")} aide={t("referentiel.champ.aideEffetDu")} nom="effetDu" type="date"
          erreur={creation.error} />
        <button type="submit" disabled={creation.isPending}>{t("referentiel.valeurs.ajouter")}</button>
      </form>
    </ModaleDialogue>
  );
}
