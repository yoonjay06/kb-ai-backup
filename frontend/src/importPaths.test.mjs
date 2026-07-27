import assert from 'node:assert/strict';
import { existsSync, readdirSync, readFileSync, statSync } from 'node:fs';
import { dirname, extname, join, normalize } from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';

const sourceRoot = dirname(fileURLToPath(import.meta.url));
const sourceExtensions = ['.js', '.jsx', '.mjs'];
const importExtensions = [...sourceExtensions, '.css', '.svg', '.png'];

function walk(dir) {
    return readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
        const path = join(dir, entry.name);
        if (entry.isDirectory()) {
            return walk(path);
        }
        return sourceExtensions.includes(extname(entry.name)) ? [path] : [];
    });
}

function importSpecifiers(source) {
    return [...source.matchAll(/import\s+(?:[^'"]+\s+from\s+)?['"]([^'"]+)['"]/g)]
        .map((match) => match[1])
        .filter((specifier) => specifier.startsWith('.'));
}

function resolveImport(importer, specifier) {
    const basePath = normalize(join(dirname(importer), specifier));
    const candidates = existsSync(basePath) && statSync(basePath).isFile()
        ? [basePath]
        : importExtensions.map((extension) => `${basePath}${extension}`);
    if (existsSync(basePath) && statSync(basePath).isDirectory()) {
        candidates.push(...sourceExtensions.map((extension) => join(basePath, `index${extension}`)));
    }
    return candidates.find((candidate) => existsSync(candidate));
}

function assertPathCaseMatches(path) {
    const relativeParts = normalize(path).slice(normalize(sourceRoot).length).split(/[\\/]/).filter(Boolean);
    let current = sourceRoot;
    for (const part of relativeParts) {
        const actualEntry = readdirSync(current).find((entry) => entry === part);
        assert.equal(actualEntry, part, `Import path case does not match filesystem: ${path}`);
        current = join(current, part);
    }
}

test('relative imports match real filesystem casing', () => {
    for (const file of walk(sourceRoot)) {
        const source = readFileSync(file, 'utf8');
        for (const specifier of importSpecifiers(source)) {
            const resolved = resolveImport(file, specifier);
            assert.ok(resolved, `Missing relative import "${specifier}" from ${file}`);
            assertPathCaseMatches(resolved);
        }
    }
});
