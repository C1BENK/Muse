// Signs a theme payload JSON file and writes the manifest the app fetches.
//
// Usage:
//   node theme-tools/sign-manifest.mjs <payload.json> [manifest.json]
//
// The payload is compacted to a single JSON string, signed with ECDSA P-256
// (SHA-256, DER), and wrapped as { "payload": "...", "signature": "..." }.
// The app verifies the signature over the exact payload string, then parses
// that string as the theme payload.
import { createPrivateKey, sign } from 'node:crypto'
import { readFileSync, writeFileSync } from 'node:fs'
import { dirname, join, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const here = dirname(fileURLToPath(import.meta.url))
const keyPath = process.env.MUSE_THEME_PRIVATE_KEY || join(here, 'keys', 'private-key.pem')

const [payloadArg, outputArg] = process.argv.slice(2)
if (!payloadArg) {
  console.error('Usage: node theme-tools/sign-manifest.mjs <payload.json> [manifest.json]')
  process.exit(1)
}

const payloadPath = resolve(payloadArg)
const payload = JSON.parse(readFileSync(payloadPath, 'utf8').replace(/^\uFEFF/, ''))
const canonical = JSON.stringify(payload)
const signature = sign(
  'sha256',
  Buffer.from(canonical, 'utf8'),
  { key: createPrivateKey(readFileSync(keyPath, 'utf8')), dsaEncoding: 'der' },
).toString('base64')

const manifest = JSON.stringify({ payload: canonical, signature }, null, 2) + '\n'
const outPath = outputArg ? resolve(outputArg) : join(dirname(payloadPath), 'manifest.json')
writeFileSync(outPath, manifest)
console.log('Wrote', outPath)
