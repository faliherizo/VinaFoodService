import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCreerInstallation } from "../../application/cas-utilisation/useCreerInstallation";
import { useRegions } from "../../application/cas-utilisation/useRegions";
import { useTypesSite } from "../../application/cas-utilisation/useTypesStructure";
import { normaliserCode } from "../../domaine/regle/normaliserCode";

interface Proprietes {
  readonly onFermer: () => void;
}

/**
 * Fuseaux IANA connus du navigateur, sans les décalages fixes que le serveur refuse (UTC, Etc/…, SystemV/…) ; le serveur reste
 * seul juge (il refuse un fuseau inconnu, par champ).
 */
const FUSEAUX = Intl.supportedValuesOf("timeZone")
  .filter((fuseau) => fuseau.includes("/") && !fuseau.startsWith("Etc/") && !fuseau.startsWith("SystemV/"))
  .map((fuseau) => ({ valeur: fuseau, libelle: fuseau }));

/** Création d'un site (VF-01a, CA-2) : région, fuseau, capacité et type facultatifs ; se ferme une fois enregistré. */
export function ModaleNouvelleInstallation({ onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const creation = useCreerInstallation();
  const types = (useTypesSite().data ?? []).filter((type) => type.estEnVigueur)
    .map((type) => ({ valeur: type.id, libelle: libelleTraduit(type.libelles, i18n.language, type.code) }));
  const regions = (useRegions().data ?? [])
    .map((region) => ({ valeur: region.id, libelle: t("organisation.regions.element", { code: region.code, nom: region.nom }) }));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    creation.mutate(
      { code: normaliserCode(valeurDuChamp(donnees, "code")), nom: valeurDuChamp(donnees, "nom"), activeDu: valeurDuChamp(donnees, "activeDu"),
        typeId: valeurDuChamp(donnees, "typeId"), regionId: valeurDuChamp(donnees, "regionId"), fuseau: valeurDuChamp(donnees, "fuseau"),
        capacite: valeurDuChamp(donnees, "capacite") },
      { onSuccess: onFermer },
    );
  };
  return (
    <ModaleDialogue titre={t("organisation.creation.titre")} onFermer={onFermer}>
      {creation.isError && <AlerteErreur erreur={creation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("organisation.champ.code")} aide={t("organisation.champ.aideCode")} nom="code" erreur={creation.error} />
        <ChampFormulaire libelle={t("organisation.champ.nom")} nom="nom" erreur={creation.error} />
        <ChampFormulaire libelle={t("organisation.creation.activeDu")} aide={t("organisation.creation.aideActiveDu")} nom="activeDu"
          type="date" erreur={creation.error} />
        <ChampSelection libelle={t("organisation.creation.region")} nom="regionId" options={regions}
          optionVide={t("organisation.creation.aucuneRegion")} erreur={creation.error} />
        <ChampSelection libelle={t("organisation.creation.fuseau")} aide={t("organisation.creation.aideFuseau")} nom="fuseau" options={FUSEAUX}
          optionVide={t("organisation.creation.fuseauPlateforme")} erreur={creation.error} />
        <ChampFormulaire libelle={t("organisation.creation.capacite")} aide={t("organisation.creation.aideCapacite")} nom="capacite"
          type="number" erreur={creation.error} />
        <ChampSelection libelle={t("organisation.creation.type")} nom="typeId" options={types} optionVide={t("organisation.type.aucun")}
          erreur={creation.error} />
        <button type="submit" disabled={creation.isPending}>{t("organisation.creation.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
