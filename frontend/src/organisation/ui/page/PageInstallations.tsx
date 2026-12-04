import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useInstallations } from "../../application/cas-utilisation/useInstallations";
import { useRegions } from "../../application/cas-utilisation/useRegions";
import { useTypesSite } from "../../application/cas-utilisation/useTypesStructure";
import type { Installation } from "../../domaine/modele/Installation";
import { TableauInstallations } from "../composant/TableauInstallations";
import { ModaleFermetureInstallation } from "../modale/ModaleFermetureInstallation";
import { ModaleLieuxStockage } from "../modale/ModaleLieuxStockage";
import { ModaleModificationInstallation } from "../modale/ModaleModificationInstallation";
import { ModaleNouvelleInstallation } from "../modale/ModaleNouvelleInstallation";
import { ModaleParametresOrganisation } from "../modale/ModaleParametresOrganisation";
import { ModaleRegions } from "../modale/ModaleRegions";

type Modale =
  | { readonly nature: "creation" }
  | { readonly nature: "parametres" }
  | { readonly nature: "regions" }
  | { readonly nature: "modification"; readonly installation: Installation }
  | { readonly nature: "lieux"; readonly installation: Installation }
  | { readonly nature: "fermeture"; readonly installation: Installation };

interface ProprietesModale {
  readonly modale: Modale;
  readonly onFermer: () => void;
}

/** Une seule modale montée à la fois ; la démonter la ferme. */
function ModaleCourante({ modale, onFermer }: ProprietesModale) {
  switch (modale.nature) {
    case "creation":
      return <ModaleNouvelleInstallation onFermer={onFermer} />;
    case "parametres":
      return <ModaleParametresOrganisation onFermer={onFermer} />;
    case "regions":
      return <ModaleRegions onFermer={onFermer} />;
    case "modification":
      return <ModaleModificationInstallation installation={modale.installation} onFermer={onFermer} />;
    case "lieux":
      return <ModaleLieuxStockage installation={modale.installation} onFermer={onFermer} />;
    case "fermeture":
      return <ModaleFermetureInstallation installation={modale.installation} onFermer={onFermer} />;
  }
}

interface ProprietesListe {
  readonly onOuvrir: (modale: Modale) => void;
}

/** États de la liste : chargement, erreur annoncée, liste vide, sites. */
function ListeInstallations({ onOuvrir }: ProprietesListe) {
  const { t } = useTranslation();
  const installations = useInstallations();
  const types = useTypesSite();
  const regions = useRegions();
  if (installations.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (installations.isError) return <AlerteErreur erreur={installations.error} />;
  if (installations.data.length === 0) return <p>{t("organisation.aucune")}</p>;
  return (
    <TableauInstallations installations={installations.data} types={types.data ?? []} regions={regions.data ?? []}
      onModifier={(installation) => onOuvrir({ nature: "modification", installation })}
      onLieux={(installation) => onOuvrir({ nature: "lieux", installation })}
      onFermer={(installation) => onOuvrir({ nature: "fermeture", installation })} />
  );
}

/** Console d'administration du tenant : régions, sites (création VF-01a, modification VF-01d) et lieux de stockage. */
export function PageInstallations() {
  const { t } = useTranslation();
  const [modale, setModale] = useState<Modale | null>(null);
  return (
    <main>
      <h1>{t("organisation.titre")}</h1>
      <div className="actions">
        <button type="button" onClick={() => setModale({ nature: "creation" })}>{t("organisation.nouvelle")}</button>
        <button type="button" onClick={() => setModale({ nature: "regions" })}>{t("organisation.regions.ouvrir")}</button>
        <button type="button" onClick={() => setModale({ nature: "parametres" })}>{t("organisation.parametres.ouvrir")}</button>
      </div>
      <ListeInstallations onOuvrir={setModale} />
      {modale !== null && <ModaleCourante modale={modale} onFermer={() => setModale(null)} />}
    </main>
  );
}
