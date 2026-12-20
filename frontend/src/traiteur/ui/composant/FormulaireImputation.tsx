import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import {
  useImputationTraiteur, useRechargerImputationTraiteur, useRemplacerImputationTraiteur,
} from "../../application/cas-utilisation/useTraiteur";
import type { CategorieImputation, ImputationTraiteur, Reference } from "../../domaine/modele/Traiteur";
import { libelleReference } from "../../domaine/regle/traiteur";
import { ChampTraiteur } from "./ChampTraiteur";

const CATEGORIES: readonly CategorieImputation[] = ["CONSOMMATION", "ENGAGEMENT", "AUCUNE"];

/** Catégorie budgétaire : liste fermée d'invariants du domaine (ADR 0176), reliée à son erreur (WCAG 3.3.1). */
function ChampCategorie({ initiale, erreur }: { readonly initiale: CategorieImputation; readonly erreur: unknown }) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("categorie") : undefined;
  const descriptions = [`${id}-aide`, code === undefined ? null : `${id}-erreur`].filter(Boolean).join(" ");
  return (
    <div className="champ">
      <label htmlFor={id}>{t("traiteur.parametres.categorie")}</label>
      <p id={`${id}-aide`}>{t("traiteur.parametres.aideCategorie")}</p>
      <select id={id} name="categorie" defaultValue={initiale} aria-invalid={code !== undefined} aria-describedby={descriptions}>
        {CATEGORIES.map((categorie) => (
          <option key={categorie} value={categorie}>{t(`traiteur.parametres.categories.${categorie}`)}</option>
        ))}
      </select>
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}

/** Montant initial d'un type : celui du forfait enregistré, vide sinon (vaut 0). */
function montantInitial(imputation: ImputationTraiteur, typeId: string): string {
  const forfait = imputation.forfaits.find((existant) => existant.typeTraiteurId === typeId);
  return forfait === undefined ? "" : String(forfait.montantParPersonne);
}

interface Proprietes {
  readonly imputation: ImputationTraiteur;
  /** Types de service en vigueur : un forfait par type, transmis à son rang. */
  readonly types: readonly Reference[];
  readonly onFermer: () => void;
}

/** Remplacement sur la version lue (ADR 0040) : un conflit nomme l'auteur et propose de recharger, sans effacer la saisie. */
function Formulaire({ imputation, types, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const remplacement = useRemplacerImputationTraiteur();
  const rechargement = useRechargerImputationTraiteur();
  const [version, setVersion] = useState(imputation.version);
  const conflit = remplacement.error instanceof ErreurApi ? remplacement.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    const forfaits = types.map((type, rang) => ({ typeTraiteurId: type.id,
      montantParPersonne: valeurDuChamp(donnees, `forfaits[${String(rang)}].montantParPersonne`) }));
    remplacement.mutate({ version, saisie: { categorie: valeurDuChamp(donnees, "categorie") as CategorieImputation, forfaits } },
      { onSuccess: onFermer });
  };
  const recharger = () => {
    rechargement.mutate(undefined, { onSuccess: (relue) => { setVersion(relue.version); remplacement.reset(); } });
  };
  return (
    <>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={rechargement.isPending} onRecharger={recharger} />}
      {remplacement.isError && conflit === null && <AlerteErreur erreur={remplacement.error} />}
      {rechargement.isSuccess && <p role="status">{t("traiteur.parametres.rappelImputation")}</p>}
      <form onSubmit={soumettre} noValidate aria-label={t("traiteur.parametres.ongletImputation")}>
        <ChampCategorie initiale={imputation.categorie} erreur={remplacement.error} />
        <fieldset className="champ-formulaire">
          <legend>{t("traiteur.parametres.forfaits")}</legend>
          <p>{t(types.length === 0 ? "traiteur.parametres.aucunType" : "traiteur.parametres.aideForfaits")}</p>
          {types.map((type, rang) => (
            <ChampTraiteur key={type.id} nom={`forfaits[${String(rang)}].montantParPersonne`} type="number"
              libelle={t("traiteur.parametres.forfait", { type: libelleReference(types, type.id, i18n.language) })}
              valeurInitiale={montantInitial(imputation, type.id)} erreur={remplacement.error} />
          ))}
        </fieldset>
        <button type="submit" disabled={remplacement.isPending}>{t("traiteur.parametres.enregistrerImputation")}</button>
      </form>
    </>
  );
}

/** Imputation au budget des services servis (ADR 0176) : catégorie budgétaire et forfait par personne de chaque type en vigueur. */
export function FormulaireImputation({ types, onFermer }: Omit<Proprietes, "imputation">) {
  const { t } = useTranslation();
  const imputation = useImputationTraiteur();
  return (
    <>
      <p>{t("traiteur.parametres.explicationImputation")}</p>
      {imputation.isSuccess && <Formulaire imputation={imputation.data} types={types} onFermer={onFermer} />}
      {imputation.isError && <AlerteErreur erreur={imputation.error} />}
      {imputation.isPending && <p role="status">{t("commun.chargement")}</p>}
    </>
  );
}
