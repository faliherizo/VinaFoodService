import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDesignerCatalogueTypes } from "../../application/cas-utilisation/useDesignerCatalogueTypes";
import { useParametresOrganisation } from "../../application/cas-utilisation/useParametresOrganisation";

interface Proprietes {
  readonly onFermer: () => void;
}

/** Le tenant désigne lesquels de ses catalogues fournissent les types de site et de lieu (VF-01a, CA-4) : aucun nom n'est figé. */
export function ModaleParametresOrganisation({ onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const parametres = useParametresOrganisation();
  const designation = useDesignerCatalogueTypes();
  const catalogues = (parametres.data?.catalogues ?? []).map((catalogue) => ({
    valeur: catalogue.id, libelle: `${catalogue.code} — ${libelleTraduit(catalogue.libelles, i18n.language, catalogue.code)}`,
  }));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    designation.mutate({ typesSite: valeurDuChamp(donnees, "catalogueTypesInstallationId"),
      typesLieux: valeurDuChamp(donnees, "catalogueTypesLieuxId") }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("organisation.parametres.titre")} onFermer={onFermer}>
      <p>{t("organisation.parametres.explication")}</p>
      {parametres.isPending && <p role="status">{t("commun.chargement")}</p>}
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {designation.isError && <AlerteErreur erreur={designation.error} />}
      {parametres.data !== undefined && (
        <form onSubmit={soumettre} noValidate>
          <ChampSelection libelle={t("organisation.parametres.catalogue")} nom="catalogueTypesInstallationId"
            options={catalogues} optionVide={t("organisation.parametres.aucun")}
            valeurInitiale={parametres.data.catalogueTypesInstallationId ?? ""} erreur={designation.error} />
          <ChampSelection libelle={t("organisation.parametres.catalogueLieux")} nom="catalogueTypesLieuxId"
            options={catalogues} optionVide={t("organisation.parametres.aucun")}
            valeurInitiale={parametres.data.catalogueTypesLieuxId ?? ""} erreur={designation.error} />
          <button type="submit" disabled={designation.isPending}>{t("organisation.parametres.enregistrer")}</button>
        </form>
      )}
    </ModaleDialogue>
  );
}
