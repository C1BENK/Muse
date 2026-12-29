// Generates the ECDSA P-256 key pair used to sign published theme manifests.
// The private key stays in theme-tools/keys/ (gitignored); the public key is
// embedded in app/src/main/java/com/c1benk/muse/theming/ThemeSignature.kt.
import { generateKeyPairSync } from 'node:crypto'
import { existsSync, mkdirSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const here = dirname(fileURLToPath(import.meta.url))
const keysDir = join(here, 'keys')
const privatePath = join(keysDir, 'private-key.pem')
const publicPath = join(keysDir, 'public-key.pem')

if (existsSync(privatePath)) {
  console.error('Private key already exists:', privatePath)
  process.exit(1)
}

mkdirSync(keysDir, { recursive: true })
const { publicKey, privateKey } = generateKeyPairSync('ec', { namedCurve: 'prime256v1' })
writeFileSync(privatePath, privateKey.export({ type: 'pkcs8', format: 'pem' }), { mode: 0o600 })
writeFileSync(publicPath, publicKey.export({ type: 'spki', format: 'pem' }))

console.log('Wrote', privatePath)
console.log('Wrote', publicPath)
console.log('SPKI base64 for ThemeSignature.kt:')
console.log(publicKey.export({ type: 'spki', format: 'der' }).toString('base64'))
