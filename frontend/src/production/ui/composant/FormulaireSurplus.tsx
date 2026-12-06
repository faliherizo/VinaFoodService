import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { useEnregistrerSurplus, useParametresProduction } from "../../application/cas-utilisation/useProduction";
import type { Mets, ReferencesProduction } from "../../domaine/modele/Production";
import { enVigueur, libelleReference, limiteParDefaut } from "../../domaine/regle/production";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { ChampMets } from "./ChampMets";

interface Proprietes {
  readonly siteId: string;
  readonly jour: string;
  readonly typeRepasId: string;
  readonly references: ReferencesProduction;
}

/** Date limite appliquée sans saisie : le jour plus la durée de conservation du tenant, calculée et non saisie. */
function LimiteParDefaut({ jour }: { readonly jour: string }) {
  const { t, i18n } = useTranslation();
  const parametres = useParametresProduction();
  if (parametres.data === undefined) return null;
  const limite = limiteParDefaut(jour, parametres.data.dureeConservationSurplusJours);
  return (
    <p>
      {t("production.surplus.limiteParDefaut")} <output>{formaterDateCivile(limite, i18n.language)}</output>
    </p>
  );
}

/** Saisie d'un surplus (EF-45) : mets, repas, portions, lieu de stockage du site, date limite facultative. */
export function FormulaireSurplus({ siteId, jour, typeRepasId, references }: Proprietes) {
  const { t, i18n } = useTranslation();
  const enregistrement = useEnregistrerSurplus();
  const [mets, setMets] = useState<Mets | null>(null);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = evenement.currentTarget;
    const donnees = new FormData(formulaire);
    enregistrement.mutate({ siteId, jour, typeRepasId: valeurDuChamp(donnees, "typeRepasId"), recetteId: mets?.id ?? "",
      portions: valeurDuChamp(donnees, "portions"), utiliserAuPlusTard: valeurDuChamp(donnees, "utiliserAuPlusTard"),
      lieuId: valeurDuChamp(donnees, "lieuId") }, { onSuccess: () => { formulaire.reset(); setMets(null); } });
  };
  const repas = enVigueur(references.typesRepas).map((type) => ({ valeur: type.id,
    libelle: libelleReference(references.typesRepas, type.id, i18n.language) }));
  const lieux = references.lieux.map((lieu) => ({ valeur: lieu.id, libelle: `${lieu.code} — ${lieu.nom}` }));
  return (
    <form onSubmit={soumettre} noValidate aria-label={t("production.surplus.formulaire")} className="formulaire-registre">
      {enregistrement.isError && <AlerteErreur erreur={enregistrement.error} />}
      <ChampMets libelle={t("production.surplus.mets")} nom="recetteId" erreur={enregistrement.error} choisi={mets} onChoisir={setMets} />
      <ChampSelection libelle={t("production.surplus.repas")} nom="typeRepasId" options={repas} optionVide={t("production.choix.choisir")}
        valeurInitiale={typeRepasId} erreur={enregistrement.error} />
      <ChampFormulaire libelle={t("production.surplus.portions")} nom="portions" erreur={enregistrement.error} />
      <ChampSelection libelle={t("production.surplus.lieu")} nom="lieuId" options={lieux} optionVide={t("production.choix.choisir")}
        erreur={enregistrement.error} aide={t("production.surplus.aideLieu")} />
      <ChampFormulaire libelle={t("production.surplus.limite")} nom="utiliserAuPlusTard" type="date" erreur={enregistrement.error}
        aide={t("production.surplus.aideLimite")} />
      <LimiteParDefaut jour={jour} />
      <button type="submit" className="pleine-largeur" disabled={enregistrement.isPending}>{t("production.surplus.enregistrer")}</button>
      <p role="status" aria-live="polite">{enregistrement.isSuccess ? t("production.surplus.enregistre") : ""}</p>
    </form>
  );
}
