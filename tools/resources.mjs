import fs from 'node:fs'
import { pathToFileURL } from 'node:url'
import path from 'node:path'

const [ubo, brave, target] = process.argv.slice(2)
const file = path.resolve(ubo, 'src/js/resources/scriptlets.js')
const { builtinScriptlets } = await import(pathToFileURL(file))
const scriptlets = builtinScriptlets.map(s => ({
    name: s.name,
    aliases: s.aliases ?? [],
    kind: { mime: s.name.endsWith('.fn') ? 'fn/javascript' : 'application/javascript' },
    content: Buffer.from(s.fn.toString()).toString('base64'),
    dependencies: s.dependencies ?? [],
}))
const own = JSON.parse(fs.readFileSync(path.join(brave, 'dist/resources.json')))
const names = new Set(own.map(r => r.name))
fs.mkdirSync(path.dirname(target), { recursive: true })
fs.writeFileSync(target, JSON.stringify([...own, ...scriptlets.filter(s => !names.has(s.name))]))
