import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { Link, useNavigate } from "react-router";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCreerRecette } from "../../application/cas-utilisation/useRecette";
import type { References } from "../../domaine/modele/Recette";
import { optionsReferences } from "../../domaine/regle/references";

interface Proprietes {
  readonly references: References;
  readonly onFermer: () => void;
}

const DOUBLON = "recette.mets.deja-existant";

/** Le doublon (EF-01) propose d'ouvrir la recette existante : le bottin filtré par ce nom, d'où en proposer une nouvelle version. */
function LienRecetteExistante({ nom, onFermer }: { readonly nom: string; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const adresse = `/planification/recettes?${new URLSearchParams({ recherche: nom.trim() }).toString()}`;
  return <p><Link to={adresse} onClick={onFermer}>{t("recette.creation.ouvrirExistante")}</Link></p>;
}

/** Nouvelle recette (CA-1, CA-2) : nom du mets, type de plat et portions de base ; une fois créée, sa fiche s'ouvre. */
export function ModaleNouvelleRecette({ references, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const creation = useCreerRecette();
  const naviguer = useNavigate();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    creation.mutate({ nom: valeurDuChamp(donnees, "nom"), typePlatId: valeurDuChamp(donnees, "typePlatId"),
      portionsBase: valeurDuChamp(donnees, "portionsBase") },
    { onSuccess: (id) => { void naviguer(`/planification/recettes/${encodeURIComponent(id)}`); } });
  };
  const doublon = creation.error instanceof ErreurApi && creation.error.code === DOUBLON ? creation.variables : undefined;
  return (
    <ModaleDialogue titre={t("recette.creation.titre")} onFermer={onFermer}>
      {creation.isError && <AlerteErreur erreur={creation.error} />}
      {doublon !== undefined && <LienRecetteExistante nom={doublon.nom} onFermer={onFermer} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("recette.creation.nom")} aide={t("recette.creation.aideNom")} nom="nom" erreur={creation.error} />
        <ChampSelection libelle={t("recette.creation.typePlat")} nom="typePlatId" optionVide={t("recette.creation.choisir")}
          options={optionsReferences(references.typesPlat, i18n.language)} erreur={creation.error} />
        <ChampFormulaire libelle={t("recette.creation.portionsBase")} aide={t("recette.creation.aidePortions")} nom="portionsBase"
          erreur={creation.error} />
        <button type="submit" disabled={creation.isPending}>{t("recette.creation.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
