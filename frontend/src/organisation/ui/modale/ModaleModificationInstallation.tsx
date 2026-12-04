import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useModifierInstallation } from "../../application/cas-utilisation/useModifierInstallation";
import { useRechargerInstallation } from "../../application/cas-utilisation/useRechargerInstallation";
import { useRegions } from "../../application/cas-utilisation/useRegions";
import { fuseauxProposes, type Installation } from "../../domaine/modele/Installation";
import { RappelSiteCourant } from "../composant/RappelSiteCourant";

interface Proprietes {
  readonly installation: Installation;
  readonly onFermer: () => void;
}

/** Champs du réglage, pré-remplis avec les valeurs enregistrées ; le code, le type et la période ne s'y modifient pas. */
function ChampsReglage({ installation, erreur }: { readonly installation: Installation; readonly erreur: unknown }) {
  const { t } = useTranslation();
  const regions = (useRegions().data ?? [])
    .map((region) => ({ valeur: region.id, libelle: t("organisation.regions.element", { code: region.code, nom: region.nom }) }));
  return (
    <>
      <ChampFormulaire libelle={t("organisation.champ.nom")} nom="nom" erreur={erreur} valeurInitiale={installation.nom} />
      <ChampSelection libelle={t("organisation.creation.region")} nom="regionId" options={regions}
        optionVide={t("organisation.creation.aucuneRegion")} erreur={erreur} valeurInitiale={installation.regionId ?? ""} />
      <ChampSelection libelle={t("organisation.creation.fuseau")} nom="fuseau" options={fuseauxProposes(installation.fuseau)}
        erreur={erreur} valeurInitiale={installation.fuseau} />
      <ChampFormulaire libelle={t("organisation.creation.capacite")} aide={t("organisation.modification.aideCapacite")}
        nom="capacite" type="number" erreur={erreur} valeurInitiale={installation.capacite?.toString() ?? ""} />
    </>
  );
}

/**
 * Modification d'un site (VF-01d) : nom, région, fuseau et capacité ; se ferme une fois enregistrée. Modification concurrente
 * (ADR 0040) : la version lue accompagne l'enregistrement ; si une autre personne a enregistré entre-temps, l'alerte la nomme
 * et propose de recharger la version courante, rappelée jusqu'à l'envoi suivant ; la saisie n'est jamais effacée.
 */
export function ModaleModificationInstallation({ installation, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const modification = useModifierInstallation();
  const rechargement = useRechargerInstallation(installation.id);
  const [version, setVersion] = useState(installation.version);
  const [rappel, setRappel] = useState<Installation | null>(null);
  const conflit = modification.error instanceof ErreurApi ? modification.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    setRappel(null);
    modification.mutate({ installation: installation.id, version, reglage: { nom: valeurDuChamp(donnees, "nom"),
      fuseau: valeurDuChamp(donnees, "fuseau"), regionId: valeurDuChamp(donnees, "regionId"),
      capacite: valeurDuChamp(donnees, "capacite") } }, { onSuccess: onFermer });
  };
  const recharger = () => {
    rechargement.mutate(undefined, { onSuccess: (relu) => { setVersion(relu.version); setRappel(relu); modification.reset(); } });
  };
  return (
    <ModaleDialogue titre={t("organisation.modification.titre", { code: installation.code })} onFermer={onFermer}>
      <p>{t("organisation.modification.explication")}</p>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={rechargement.isPending} onRecharger={recharger} />}
      {modification.isError && conflit === null && <AlerteErreur erreur={modification.error} />}
      {rechargement.isError && <AlerteErreur erreur={rechargement.error} />}
      <RappelSiteCourant rappel={rappel} />
      <form onSubmit={soumettre} noValidate>
        <ChampsReglage installation={installation} erreur={modification.error} />
        <button type="submit" disabled={modification.isPending}>{t("organisation.modification.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
