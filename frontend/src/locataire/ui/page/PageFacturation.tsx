import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { useCalculerPrefactures, useCreerTaxe, useExporterPrefactures, useModifierTaxe, useValiderPrefacture }
  from "../../application/cas-utilisation/useCommandesPlateforme";
import { usePrefactures, useTaxes } from "../../application/cas-utilisation/useLecturesPlateforme";
import type { FormatPrefactures, Prefacture, Taxe } from "../../domaine/modele/Locataire";
import { moisPrecedent } from "../../domaine/regle/offres";
import { TableauPrefactures } from "../composant/TableauPrefactures";
import { TableauTaxes } from "../composant/TableauTaxes";
import { ModaleConfirmation } from "../modale/ModaleConfirmation";
import { ModaleTaxe } from "../modale/ModaleTaxe";

const FORMATS: readonly FormatPrefactures[] = ["csv", "xlsx"];

/** Création ou modification d'une taxe : chaque mutation garde son erreur, oubliée à la fermeture. */
function EditionTaxe({ taxe, onFermer }: { readonly taxe: Taxe | null; readonly onFermer: () => void }) {
  const creer = useCreerTaxe();
  const modifier = useModifierTaxe(taxe?.id ?? "");
  const mutation = taxe === null ? creer : modifier;
  return (
    <ModaleTaxe taxe={taxe} erreur={mutation.error} enCours={mutation.isPending} onFermer={onFermer} onEnregistrer={(saisie) => {
      if (taxe === null) creer.mutate(saisie, { onSuccess: onFermer });
      else modifier.mutate(saisie, { onSuccess: onFermer });
    }} />
  );
}

/** Taxes de la plateforme (MT-10 c, règle 2, UI-58) : appliquées au sous-total de chaque préfacture, par rang. */
function Taxes() {
  const { t } = useTranslation();
  const taxes = useTaxes();
  const [edition, setEdition] = useState<{ readonly taxe: Taxe | null } | null>(null);
  return (
    <section aria-labelledby="titre-taxes">
      <h2 id="titre-taxes">{t("plateforme.taxes.titre")}</h2>
      <p>{t("plateforme.taxes.explication")}</p>
      <div className="actions"><button type="button" onClick={() => { setEdition({ taxe: null }); }}>{t("plateforme.taxes.nouvelle")}</button></div>
      {taxes.isError && <AlerteErreur erreur={taxes.error} />}
      {taxes.data?.length === 0 && <p>{t("plateforme.taxes.aucune")}</p>}
      {taxes.data !== undefined && taxes.data.length > 0 && <TableauTaxes taxes={taxes.data} onModifier={(taxe) => { setEdition({ taxe }); }} />}
      {edition !== null && <EditionTaxe taxe={edition.taxe} onFermer={() => { setEdition(null); }} />}
    </section>
  );
}

/** Export des préfactures validées de la période vers le logiciel comptable. */
function Exports({ periode }: { readonly periode: string }) {
  const { t } = useTranslation();
  const exporter = useExporterPrefactures();
  const enregistrer = useEnregistrerFichier();
  return (
    <div className="actions">
      {FORMATS.map((format) => (
        <button key={format} type="button" disabled={exporter.isPending}
          onClick={() => { exporter.mutate({ periode, format }, { onSuccess: enregistrer }); }}>{t(`plateforme.prefactures.exporter.${format}`)}</button>
      ))}
      {exporter.isError && <AlerteErreur erreur={exporter.error} />}
    </div>
  );
}

/** Validation confirmée d'une préfacture ; l'erreur est oubliée à la fermeture. */
function Validation({ prefacture, onFermer }: { readonly prefacture: Prefacture; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const valider = useValiderPrefacture();
  const fermer = () => { valider.reset(); onFermer(); };
  return (
    <ModaleConfirmation titre={t("plateforme.prefactures.valider")} message={t("plateforme.prefactures.avertissement", { nom: prefacture.nomLocataire })}
      action={t("plateforme.prefactures.valider")} erreur={valider.error} enCours={valider.isPending}
      onConfirmer={() => { valider.mutate(prefacture.id, { onSuccess: fermer }); }} onFermer={fermer} />
  );
}

/** Préfactures d'une période (MT-10 c, règles 3 à 5, UI-57) : calcul, validation confirmée, export des préfactures validées. */
function Prefactures({ periodeInitiale }: { readonly periodeInitiale: string }) {
  const { t } = useTranslation();
  const [periode, setPeriode] = useState(periodeInitiale);
  const [aValider, setAValider] = useState<Prefacture | null>(null);
  const prefactures = usePrefactures(periode);
  const calculer = useCalculerPrefactures();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const choisie = valeurDuChamp(new FormData(evenement.currentTarget), "periode");
    setPeriode(choisie);
    calculer.mutate(choisie);
  };
  return (
    <section aria-labelledby="titre-prefactures">
      <h2 id="titre-prefactures">{t("plateforme.prefactures.titre")}</h2>
      <p>{t("plateforme.prefactures.explication")}</p>
      <form onSubmit={soumettre} noValidate aria-label={t("plateforme.prefactures.calculer")}>
        <ChampFormulaire libelle={t("plateforme.prefactures.periode")} nom="periode" erreur={calculer.error} aide={t("plateforme.prefactures.aidePeriode")}
          valeurInitiale={periodeInitiale} />
        <button type="submit" className="principal" disabled={calculer.isPending}>{t("plateforme.prefactures.calculer")}</button>
      </form>
      {calculer.isError && <AlerteErreur erreur={calculer.error} />}
      {calculer.data !== undefined && <p role="status">{t("plateforme.prefactures.calculees", { count: calculer.data })}</p>}
      {prefactures.data?.length === 0 && <p>{t("plateforme.prefactures.aucune")}</p>}
      {prefactures.data !== undefined && prefactures.data.length > 0 && <TableauPrefactures prefactures={prefactures.data} onValider={setAValider} />}
      <Exports periode={periode} />
      {aValider !== null && <Validation prefacture={aValider} onFermer={() => { setAValider(null); }} />}
    </section>
  );
}

/** Facturation des tenants (MT-10 c, UI-57, UI-58) : taxes de la plateforme, puis préfactures d'une période. */
export function PageFacturation() {
  const { t } = useTranslation();
  const [periodeInitiale] = useState(() => moisPrecedent(new Date()));
  return (
    <main>
      <h1>{t("plateforme.facturation.titre")}</h1>
      <p>{t("plateforme.facturation.explication")}</p>
      <Taxes />
      <Prefactures periodeInitiale={periodeInitiale} />
    </main>
  );
}
