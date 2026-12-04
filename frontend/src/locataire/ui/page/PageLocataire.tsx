import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useApprouverDestruction, useAttribuerOffre, useDefinirModules, useDemanderDestruction, useReactiverLocataire, useSuspendreLocataire }
  from "../../application/cas-utilisation/useCommandesPlateforme";
import { useAbonnement, useDestruction, useLocataire, useModulesLocataire } from "../../application/cas-utilisation/useLecturesPlateforme";
import type { Locataire } from "../../domaine/modele/Locataire";
import { ActionsStatut } from "../composant/ActionsStatut";
import { SectionAbonnement } from "../composant/SectionAbonnement";
import { SectionDestruction } from "../composant/SectionDestruction";
import { SectionModules } from "../composant/SectionModules";
import { ModaleAbonnement } from "../modale/ModaleAbonnement";
import { ModaleConfirmation } from "../modale/ModaleConfirmation";
import { ModaleModules } from "../modale/ModaleModules";
import { ModaleMotif } from "../modale/ModaleMotif";
import { SectionFournisseurIdentite } from "../composant/SectionFournisseurIdentite";
import { RelevesLicencesLocataire } from "../composant/RelevesLicencesLocataire";
import { ModaleFournisseurIdentite } from "../modale/ModaleFournisseurIdentite";
import { useFournisseurIdentiteTenant } from "../../application/cas-utilisation/useLecturesPlateforme";
import { useDefinirFournisseurIdentite } from "../../application/cas-utilisation/useCommandesPlateforme";

type Modale = "suspension" | "reactivation" | "demande" | "approbation" | "modules" | null;

/** Profil et statut d'un tenant. */
function Profil({ locataire }: { readonly locataire: Locataire }) {
  const { t } = useTranslation();
  return (
    <dl>
      <div><dt>{t("plateforme.champs.code")}</dt><dd>{locataire.code}</dd></div>
      <div><dt>{t("plateforme.champs.statut")}</dt><dd>{t(`plateforme.statuts.${locataire.statut}`)}</dd></div>
      <div><dt>{t("plateforme.champs.motifSuspension")}</dt><dd>{locataire.motifSuspension ?? "—"}</dd></div>
      <div><dt>{t("plateforme.champs.langues")}</dt><dd>{locataire.languesActives.join(", ")}</dd></div>
      <div><dt>{t("plateforme.champs.fuseau")}</dt><dd>{locataire.fuseauHoraire}</dd></div>
      <div><dt>{t("plateforme.champs.administrateur")}</dt><dd>{locataire.administrateurInitial}</dd></div>
    </dl>
  );
}

/** Modales de la fiche : suspension et demande motivées, réactivation et approbation confirmées. */
function Modales({ locataire, modale, onFermer }: { readonly locataire: Locataire; readonly modale: Modale; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const suspendre = useSuspendreLocataire(locataire.id);
  const reactiver = useReactiverLocataire(locataire.id);
  const demander = useDemanderDestruction(locataire.id);
  const approuver = useApprouverDestruction(locataire.id);
  const succes = { onSuccess: onFermer };
  switch (modale) {
    case "suspension":
      return <ModaleMotif titre={t("plateforme.suspension.titre")} avertissement={t("plateforme.suspension.avertissement")}
        action={t("plateforme.suspension.action")} erreur={suspendre.error} enCours={suspendre.isPending} avecCode={false}
        onValider={(motif) => { suspendre.mutate(motif, succes); }} onFermer={onFermer} />;
    case "reactivation":
      return <ModaleConfirmation titre={t("plateforme.reactivation.titre")} message={t("plateforme.reactivation.message")}
        action={t("plateforme.reactivation.action")} erreur={reactiver.error} enCours={reactiver.isPending}
        onConfirmer={() => { reactiver.mutate(undefined, succes); }} onFermer={onFermer} />;
    case "demande":
      return <ModaleMotif titre={t("plateforme.destruction.demander")} action={t("plateforme.destruction.demander")}
        avertissement={t("plateforme.destruction.avertissementDemande", { code: locataire.code })} erreur={demander.error}
        enCours={demander.isPending} avecCode onValider={(motif, code) => { demander.mutate({ motif, code }, succes); }} onFermer={onFermer} />;
    case "approbation":
      return <ModaleConfirmation titre={t("plateforme.destruction.approuver")} message={t("plateforme.destruction.avertissementApprobation")}
        action={t("plateforme.destruction.detruire")} erreur={approuver.error} enCours={approuver.isPending}
        onConfirmer={() => { approuver.mutate(undefined, succes); }} onFermer={onFermer} />;
    default:
      return null;
  }
}

/** Abonnement du tenant et attribution d'une offre en modale (MT-10 b, UI-56) ; l'erreur est oubliée à la fermeture. */
function Abonnement({ id }: { readonly id: string }) {
  const abonnement = useAbonnement(id);
  const attribuer = useAttribuerOffre(id);
  const [ouverte, setOuverte] = useState(false);
  const fermer = () => { attribuer.reset(); setOuverte(false); };
  return (
    <>
      <SectionAbonnement abonnement={abonnement.data} erreur={abonnement.error} onAttribuer={() => { setOuverte(true); }} />
      {ouverte && (
        <ModaleAbonnement offreActuelle={abonnement.data?.offre?.id} erreur={attribuer.error} enCours={attribuer.isPending} onFermer={fermer}
          onAttribuer={(offre) => { attribuer.mutate(offre, { onSuccess: fermer }); }} />
      )}
    </>
  );
}

/** Fournisseur d'identité du tenant et sa modification en modale (MT-12 a, UI-74) ; l'erreur est oubliée à la fermeture. */
function FournisseurIdentite({ id }: { readonly id: string }) {
  const fournisseur = useFournisseurIdentiteTenant(id);
  const definir = useDefinirFournisseurIdentite(id);
  const [ouverte, setOuverte] = useState(false);
  const fermer = () => { definir.reset(); setOuverte(false); };
  return (
    <>
      <SectionFournisseurIdentite fournisseur={fournisseur.data} erreur={fournisseur.error} onModifier={() => { setOuverte(true); }} />
      {ouverte && fournisseur.data !== undefined && (
        <ModaleFournisseurIdentite fournisseur={fournisseur.data} erreur={definir.error} enCours={definir.isPending} onFermer={fermer}
          onEnregistrer={(saisi) => { definir.mutate(saisi, { onSuccess: fermer }); }} />
      )}
    </>
  );
}

/**
 * Fiche d'un tenant (MT-01 bis, UI-50, MT-10 a, UI-54, MT-10 b, UI-56) : profil, suspension ou réactivation, destruction attestée,
 * abonnement, modules, fournisseur d'identité (MT-12 a, UI-74).
 */
export function PageLocataire() {
  const { t } = useTranslation();
  const id = useParams()["id"] ?? "";
  const locataire = useLocataire(id);
  const destruction = useDestruction(id);
  const modules = useModulesLocataire(id);
  const definir = useDefinirModules(id);
  const [modale, setModale] = useState<Modale>(null);
  return (
    <main>
      <p><Link to="/plateforme/locataires">{t("plateforme.retourRegistre")}</Link></p>
      {locataire.isPending && <p role="status">{t("commun.chargement")}</p>}
      {locataire.isError && <AlerteErreur erreur={locataire.error} />}
      {locataire.data !== undefined && (
        <>
          <h1>{locataire.data.nom}</h1>
          <Profil locataire={locataire.data} />
          <ActionsStatut locataire={locataire.data} estDetruit={destruction.data?.attestation != null}
            onSuspendre={() => { setModale("suspension"); }} onReactiver={() => { setModale("reactivation"); }} />
          {!destruction.isPending && (
            <SectionDestruction locataire={locataire.data} destruction={destruction.data ?? null} erreur={destruction.error}
              onDemander={() => { setModale("demande"); }} onApprouver={() => { setModale("approbation"); }} />
          )}
          <Abonnement id={id} />
          <FournisseurIdentite id={id} />
          <SectionModules modules={modules.data} erreur={modules.error} onModifier={() => { setModale("modules"); }} />
          <RelevesLicencesLocataire id={id} />
          <Modales locataire={locataire.data} modale={modale} onFermer={() => { setModale(null); }} />
          {modale === "modules" && modules.data !== undefined && (
            <ModaleModules modules={modules.data} erreur={definir.error} enCours={definir.isPending}
              onEnregistrer={(inactifs) => { definir.mutate(inactifs, { onSuccess: () => { setModale(null); } }); }}
              onFermer={() => { definir.reset(); setModale(null); }} />
          )}
        </>
      )}
    </main>
  );
}
