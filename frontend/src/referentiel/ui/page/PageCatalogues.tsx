import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useCatalogues } from "../../application/cas-utilisation/useCatalogues";
import type { ActionValeur, Catalogue, ValeurCatalogue } from "../../domaine/modele/Catalogue";
import { TableauCatalogues } from "../composant/TableauCatalogues";
import { ModaleCorrespondances } from "../modale/ModaleCorrespondances";
import { ModaleDisponibiliteValeur } from "../modale/ModaleDisponibiliteValeur";
import { ModaleModificationCatalogue } from "../modale/ModaleModificationCatalogue";
import { ModaleModificationValeur } from "../modale/ModaleModificationValeur";
import { ModaleNouveauCatalogue } from "../modale/ModaleNouveauCatalogue";
import { ModaleRetraitValeur } from "../modale/ModaleRetraitValeur";
import { ModaleValeurs } from "../modale/ModaleValeurs";

type Modale =
  | { readonly nature: "creation" }
  | { readonly nature: "modification"; readonly catalogue: Catalogue }
  | { readonly nature: "valeurs"; readonly catalogue: Catalogue }
  | { readonly nature: "valeur"; readonly catalogue: Catalogue; readonly valeur: ValeurCatalogue; readonly action: ActionValeur }
  | { readonly nature: "correspondances"; readonly catalogue: Catalogue };

interface ProprietesModale {
  readonly modale: Modale;
  readonly onOuvrir: (modale: Modale | null) => void;
}

interface ProprietesActionValeur {
  readonly catalogue: Catalogue;
  readonly valeur: ValeurCatalogue;
  readonly action: ActionValeur;
  readonly onFermer: () => void;
}

/** Modale d'une action sur une valeur ; à sa fermeture, on revient aux valeurs du même catalogue. */
function ModaleActionValeur({ catalogue, valeur, action, onFermer }: ProprietesActionValeur) {
  switch (action) {
    case "modification":
      return <ModaleModificationValeur catalogue={catalogue} valeur={valeur} onFermer={onFermer} />;
    case "retrait":
      return <ModaleRetraitValeur catalogue={catalogue} valeur={valeur} onFermer={onFermer} />;
    case "suspension":
    case "reactivation":
      return <ModaleDisponibiliteValeur catalogue={catalogue} valeur={valeur} changement={action} onFermer={onFermer} />;
  }
}

/** Une seule modale montée à la fois. */
function ModaleCourante({ modale, onOuvrir }: ProprietesModale) {
  const fermer = () => onOuvrir(null);
  switch (modale.nature) {
    case "creation":
      return <ModaleNouveauCatalogue onFermer={fermer} />;
    case "modification":
      return <ModaleModificationCatalogue catalogue={modale.catalogue} onFermer={fermer} />;
    case "valeurs":
      return <ModaleValeurs catalogue={modale.catalogue} onFermer={fermer}
        onAction={(valeur, action) => onOuvrir({ nature: "valeur", catalogue: modale.catalogue, valeur, action })} />;
    case "valeur":
      return <ModaleActionValeur catalogue={modale.catalogue} valeur={modale.valeur} action={modale.action}
        onFermer={() => onOuvrir({ nature: "valeurs", catalogue: modale.catalogue })} />;
    case "correspondances":
      return <ModaleCorrespondances catalogue={modale.catalogue} onFermer={fermer} />;
  }
}

/** États de la liste : chargement, erreur annoncée, liste vide, catalogues. */
function ListeCatalogues({ onOuvrir }: Pick<ProprietesModale, "onOuvrir">) {
  const { t } = useTranslation();
  const catalogues = useCatalogues();
  if (catalogues.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (catalogues.isError) return <AlerteErreur erreur={catalogues.error} />;
  if (catalogues.data.length === 0) return <p>{t("referentiel.catalogues.aucun")}</p>;
  return (
    <TableauCatalogues catalogues={catalogues.data}
      onModifier={(catalogue) => onOuvrir({ nature: "modification", catalogue })}
      onValeurs={(catalogue) => onOuvrir({ nature: "valeurs", catalogue })}
      onCorrespondances={(catalogue) => onOuvrir({ nature: "correspondances", catalogue })} />
  );
}

/** Console d'administration du tenant : catalogues, valeurs et correspondances de codes (MT-04, UI-34 ; MT-04 bis, UI-76). */
export function PageCatalogues() {
  const { t } = useTranslation();
  const [modale, setModale] = useState<Modale | null>(null);
  return (
    <main>
      <h1>{t("referentiel.catalogues.titre")}</h1>
      <button type="button" onClick={() => setModale({ nature: "creation" })}>{t("referentiel.catalogues.nouveau")}</button>
      <ListeCatalogues onOuvrir={setModale} />
      {modale !== null && <ModaleCourante modale={modale} onOuvrir={setModale} />}
    </main>
  );
}
