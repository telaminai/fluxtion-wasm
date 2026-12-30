// Copyright 2026 Gregory Higgins / Telamin. SPDX-License-Identifier: Apache-2.0
import assert from 'node:assert/strict';
import {execFileSync} from 'node:child_process';
import fs from 'node:fs/promises';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {createProcessor} from '../../../runtime/src/index.mjs';

const root = fileURLToPath(new URL('../', import.meta.url));
const cases = JSON.parse(await fs.readFile(path.join(root, 'web/cases.json'), 'utf8'));
const events = cases.map(test => JSON.stringify(test.input));
const dependencies = (await fs.readFile(path.join(root, 'target/runtime.classpath'), 'utf8')).trim();
const classpath = path.join(root, 'target/classes') + path.delimiter + dependencies;
const java = process.env.JAVA_HOME
    ? path.join(process.env.JAVA_HOME, 'bin', process.platform === 'win32' ? 'java.exe' : 'java') : 'java';
const output = execFileSync(java, ['-cp', classpath, 'com.acme.hello.JvmMain', ...events], {
    encoding: 'utf8', maxBuffer: 4 * 1024 * 1024
});
const jvm = output.split('\n').filter(line => line.startsWith('RESULT ')).map(line => JSON.parse(line.slice(7)));
const processor = await createProcessor(path.join(root, 'target/wasm-gc/classes.wasm'));
const host = processor.newHost('CompareHost');
const wasm = events.map(event => JSON.parse(host.step(event)));

for (const [name, rows] of Object.entries({jvm, wasm})) {
    await fs.writeFile(path.join(root, `target/${name}-results.json`), JSON.stringify(rows, null, 2) + '\n');
    assert.equal(rows.length, cases.length, `${name}: input count`);
    cases.forEach((expected, index) => {
        const actual = rows[index];
        const label = `${name}: ${expected.name}`;
        assert.deepEqual(actual.sink, expected.sink, `${label}: sink`);
        assert.equal(actual.calls, expected.calls, `${label}: complete call order`);
        assert.equal(actual.error, expected.error, `${label}: exception`);
        assert.ok(actual.audit.includes('decoder') && actual.audit.includes('trade'), `${label}: real audit`);
        assert.equal(actual.audit.includes('failed: true'), expected.error !== null, `${label}: failure marker`);
    });
}
// The host fixes its clock and drains setup audit. No audit fields are removed.
assert.deepEqual(wasm, jvm, 'WASM equals JVM, including complete audit text');
console.log(`PASS: ${cases.length} cases, independent expected values, JVM = WASM including raw audit (${process.version})`);
