import { describe, expect, it, vi } from "vitest";
import type { EvenementFlux } from "../../application/port/ClientHttp";
import { ErreurApi, RefusDebit } from "../../domaine/erreur/ErreursApi";
import { ClientHttpFetch, decouperTrames, lireTrame, reessayerDans } from "./ClientHttpFetch";

import { SessionFactice } from "../../../test/SessionFactice";

const SESSION = new SessionFactice({ jeton: "jeton-abc", locataire: "tenant-a", portee: "locataire", permissionsPlateforme: [] });

function flux(...morceaux: string[]): Response {
  const encodeur = new TextEncoder();
  const corps = new ReadableStream<Uint8Array>({ start: (controleur) => {
    morceaux.forEach((morceau) => { controleur.enqueue(encodeur.encode(morceau)); });
    controleur.close();
  } });
  return new Response(corps, { status: 200, headers: { "Content-Type": "text/event-stream" } });
}

function client(transport: typeof fetch, session = SESSION): ClientHttpFetch {
  return new ClientHttpFetch(session, () => "fr-CA", transport);
}

describe("ClientHttpFetch.ecouter — flux text/event-stream (VF-77)", () => {
  it("ouvre le flux par un GET qui porte le jeton en en-tête, jamais dans l'adresse", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(flux());
    const signal = new AbortController().signal;

    // Act
    await client(transport).ecouter("/api/v1/flux", () => undefined, signal);

    // Assert
    expect(transport).toHaveBeenCalledWith("/api/v1/flux", expect.objectContaining({ method: "GET", signal,
      headers: { Accept: "text/event-stream", Authorization: "Bearer jeton-abc", "Accept-Language": "fr-CA",
        "Content-Type": "application/json" } }));
  });

  it("livre chaque événement complet, même coupé entre deux morceaux, et ignore les battements", async () => {
    // Arrange
    const recus: EvenementFlux[] = [];
    const transport = vi.fn<typeof fetch>().mockResolvedValue(
      flux("event:non-lus\ndata:{\"nonLus\":", "2}\n\n:battement\n\n", "event:non-lus\r\ndata:{\"nonLus\":1}\r\n\r\nevent:non"));

    // Act
    await client(transport).ecouter("/api/v1/flux", (evenement) => { recus.push(evenement); }, new AbortController().signal);

    // Assert
    expect(recus).toEqual([{ nom: "non-lus", donnees: "{\"nonLus\":2}" }, { nom: "non-lus", donnees: "{\"nonLus\":1}" }]);
  });

  it("se termine sans rien livrer quand la réponse n'a pas de corps", async () => {
    // Arrange
    const surEvenement = vi.fn();
    const transport = vi.fn<typeof fetch>().mockResolvedValue(new Response(null, { status: 200 }));

    // Act
    await client(transport).ecouter("/api/v1/flux", surEvenement, new AbortController().signal);

    // Assert
    expect(surEvenement).not.toHaveBeenCalled();
  });

  it("convertit un refus du flux en ErreurApi", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(
      new Response(JSON.stringify({ code: "pilotage.avis.flux-sature" }), { status: 429 }));

    // Act
    const erreur = await client(transport).ecouter("/api/v1/flux", () => undefined, new AbortController().signal).catch((e: unknown) => e);

    // Assert
    expect(erreur).toEqual(new ErreurApi(429, "pilotage.avis.flux-sature"));
  });

  it("rend le délai Retry-After d'un refus pour débit", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(new Response(JSON.stringify({ code: "pilotage.avis.flux-sature" }),
      { status: 429, headers: { "Retry-After": "60" } }));

    // Act
    const erreur = await client(transport).ecouter("/api/v1/flux", () => undefined, new AbortController().signal).catch((e: unknown) => e);

    // Assert
    expect(erreur).toEqual(new RefusDebit("pilotage.avis.flux-sature", 60_000));
  });

  it("ferme la session quand le jeton est refusé à l'ouverture du flux", async () => {
    // Arrange
    const session = new SessionFactice({ jeton: "jeton-abc", locataire: "tenant-a", portee: "locataire", permissionsPlateforme: [] });
    const transport = vi.fn<typeof fetch>().mockResolvedValue(new Response(null, { status: 401 }));

    // Act
    await client(transport, session).ecouter("/api/v1/flux", () => undefined, new AbortController().signal).catch(() => undefined);

    // Assert
    expect(session.motifFermeture()).toBe("expiree");
  });
});

describe("reessayerDans — en-tête Retry-After (VF-77)", () => {
  it("lit un délai en secondes et ignore une date ou une absence", () => {
    // Act
    const delais = [reessayerDans(" 5 "), reessayerDans("Wed, 21 Oct 2026 07:28:00 GMT"), reessayerDans(null)];

    // Assert
    expect(delais).toEqual([5_000, null, null]);
  });
});

describe("decouperTrames et lireTrame — trames text/event-stream (VF-77)", () => {
  it("sépare les trames complètes du reste encore incomplet", () => {
    // Act
    const decoupe = decouperTrames("data:1\n\ndata:2\r\n\r\ndata:");

    // Assert
    expect(decoupe).toEqual({ trames: ["data:1", "data:2"], reste: "data:" });
  });

  it("nomme « message » un événement sans nom et joint ses lignes de données", () => {
    // Act
    const evenement = lireTrame("data: a\ndata:b\nid:7\nretry");

    // Assert
    expect(evenement).toEqual({ nom: "message", donnees: "a\nb" });
  });

  it("ne produit rien d'une trame sans donnée", () => {
    // Act
    const evenement = lireTrame("event:non-lus\n:battement");

    // Assert
    expect(evenement).toBeNull();
  });
});
