import { useEffect, useRef } from "react";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import { useFournisseurIdentite } from "../../application/cas-utilisation/useFournisseurIdentite";
import { useDelaiInactiviteTenant } from "../../application/cas-utilisation/useConnexion";
import { useRenouvelerJeton } from "../../application/cas-utilisation/useFinSession";
import { decisionRenouvellement, delaiApplicable, expirationJeton } from "../../domaine/regle/renouvellement";

/** Intervalle de contrôle de la session ouverte. */
export const INTERVALLE_CONTROLE = 15_000;
const ACTIVITES = ["pointerdown", "keydown", "wheel", "touchstart"] as const;

/**
 * Fin de session par inactivité (B.8.3, ADR 0026) pour une session ouverte par le fournisseur d'identité : toute activité est notée ;
 * à l'approche de l'échéance du jeton, il est renouvelé s'il y a eu activité dans le délai de l'organisme, sinon la session est
 * fermée (« expirée »). Quitter les pages de l'application sur une session fermée (déconnexion, expiration) fait oublier le jeton de
 * renouvellement. Le délai est le plus court de celui du fournisseur et de celui que le tenant a défini (ST-25), qui s'applique aussi
 * à une session de démonstration ou à un fournisseur qui n'en annonce pas. Une session locale (VM-02) se renouvelle par l'API de la
 * plateforme, sous le seul délai du tenant. Sans rendu visible.
 */
export function RenouvellementSession({ maintenant = Date.now }: { readonly maintenant?: () => number }) {
  const session = useSession();
  const fournisseur = useFournisseurIdentite();
  const renouveler = useRenouvelerJeton();
  const derniereActivite = useRef(maintenant());
  const delaiTenant = useDelaiInactiviteTenant();
  useEffect(() => {
    const noter = () => { derniereActivite.current = maintenant(); };
    ACTIVITES.forEach((activite) => { window.addEventListener(activite, noter, { passive: true }); });
    const controle = window.setInterval(() => {
      const inactivite = delaiApplicable(fournisseur.inactivite(), delaiTenant);
      if (inactivite === null) return;
      const decision = decisionRenouvellement({ maintenant: maintenant(), derniereActivite: derniereActivite.current, inactivite,
        expirationJeton: expirationJeton(session.jeton()) });
      if (decision === "fermer") {
        session.fermer("expiree");
      } else if (decision === "renouveler") {
        void renouveler(session.jeton()).then((jeton) => { if (jeton !== null) session.ouvrir(jeton); });
      }
    }, INTERVALLE_CONTROLE);
    return () => {
      window.clearInterval(controle);
      ACTIVITES.forEach((activite) => { window.removeEventListener(activite, noter); });
      if (!session.estOuverte()) fournisseur.oublier();
    };
  }, [session, fournisseur, renouveler, maintenant, delaiTenant]);
  return null;
}
