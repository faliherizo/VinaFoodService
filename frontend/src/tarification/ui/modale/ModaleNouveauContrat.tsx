import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { useNavigate } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { useCreerContrat } from "../../application/cas-utilisation/useTarification";
import type { References } from "../../domaine/modele/Tarification";
import { libelleFournisseur, libelleSite } from "../../domaine/regle/formatage";

interface Proprietes {
  readonly references: References;
  readonly onFermer: () => void;
}

/** Sites desservis : cases à cocher regroupées (`fieldset`), l'erreur du champ `siteIds` reliée au groupe. */
function ChoixSites({ references, erreur }: { readonly references: References; readonly erreur: unknown }) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("siteIds") : undefined;
  return (
    <fieldset className="champ-formulaire" aria-describedby={code === undefined ? undefined : `${id}-erreur`}>
      <legend>{t("tarification.contrat.sites")}</legend>
      <div className="cases-filtre">
        {references.sites.map((site) => (
          <label key={site.id} className="case">
            <input type="checkbox" name="siteIds" value={site.id} />
            {libelleSite(site)}
          </label>
        ))}
      </div>
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </fieldset>
  );
}

/** Nouveau contrat d'approvisionnement (VF-03, EF-43) : fournisseur, numéro, période et sites desservis ; ouvre ensuite sa fiche. */
export function ModaleNouveauContrat({ references, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const naviguer = useNavigate();
  const creation = useCreerContrat();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    const siteIds = donnees.getAll("siteIds").filter((site): site is string => typeof site === "string");
    creation.mutate({ fournisseurId: valeurDuChamp(donnees, "fournisseurId"), numero: valeurDuChamp(donnees, "numero"),
      debut: valeurDuChamp(donnees, "debut"), fin: valeurDuChamp(donnees, "fin"), siteIds },
    { onSuccess: (id) => { void naviguer(`/approvisionnement/prix/contrats/${encodeURIComponent(id)}`); } });
  };
  const options = references.fournisseurs.map((fournisseur) => ({ valeur: fournisseur.id, libelle: libelleFournisseur(fournisseur) }));
  return (
    <ModaleDialogue titre={t("tarification.contrat.nouveau")} onFermer={onFermer}>
      {creation.isError && <AlerteErreur erreur={creation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("tarification.contrat.fournisseur")} nom="fournisseurId" options={options}
          optionVide={t("tarification.choisir")} erreur={creation.error} />
        <ChampFormulaire libelle={t("tarification.contrat.numero")} aide={t("tarification.contrat.aideNumero")} nom="numero"
          erreur={creation.error} />
        <ChampFormulaire libelle={t("tarification.contrat.debut")} nom="debut" type="date" erreur={creation.error} />
        <ChampFormulaire libelle={t("tarification.contrat.fin")} nom="fin" type="date" erreur={creation.error} />
        <ChoixSites references={references} erreur={creation.error} />
        <button type="submit" disabled={creation.isPending}>{t("tarification.contrat.creer")}</button>
      </form>
    </ModaleDialogue>
  );
}
