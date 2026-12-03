import { describe, expect, it } from "vitest";
import { sha256 } from "./sha256";

const hexa = (octets: Uint8Array) => Array.from(octets, (octet) => octet.toString(16).padStart(2, "0")).join("");

describe("sha256", () => {
  it.each([
    ["", "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"],
    ["abc", "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"],
    ["abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq", "248d6a61d20638b8e5c026930c3e6039a33ce45964ff2167f6ecedd419db06c1"],
    ["dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk", "13d31e961a1ad8ec2f16b10c4c982e0876a878ad6df144566ee1894acb70f9c3"],
    ["é".repeat(70), "78dcf717205d89b75e2a5721fa2aa5a28c3b285ea1d60aa0d4ea967bd300bd3a"],
  ])("« %s » → %s", (texte, attendue) => {
    // Act
    const empreinte = sha256(texte);

    // Assert
    expect(hexa(empreinte)).toBe(attendue);
  });
});
