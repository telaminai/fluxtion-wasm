// Copyright 2026 Gregory Higgins / Telamin. SPDX-License-Identifier: Apache-2.0
import {createProcessor} from './index.mjs';

const status = document.querySelector('#status');
const form = document.querySelector('#trade-form');
const results = document.querySelector('#results');
let processor, host, count = 0;

function reset() {
    host = processor.newHost('CompareHost');
    results.replaceChildren();
    count = 0;
    document.querySelector('#count').textContent = '0 events';
    document.querySelector('#empty').hidden = false;
    status.textContent = 'Ready · processor runs in this browser';
}

function send(event, label = 'Trade') {
    const result = JSON.parse(host.step(JSON.stringify(event)));
    count++;
    document.querySelector('#count').textContent = `${count} event${count === 1 ? '' : 's'}`;
    document.querySelector('#empty').hidden = true;
    const card = document.createElement('article');
    card.className = result.error ? 'result failed' : 'result';
    const title = document.createElement('h3');
    title.textContent = `${count}. ${label} · ${event.symbol} / ${event.qty}`;
    const output = document.createElement('pre');
    output.className = 'output';
    output.textContent = JSON.stringify({sink: result.sink, calls: result.calls.split('|'), error: result.error}, null, 2);
    const details = document.createElement('details');
    const summary = document.createElement('summary');
    summary.textContent = 'Complete audit record';
    const audit = document.createElement('pre');
    audit.textContent = result.audit;
    details.append(summary, audit);
    card.append(title, output, details);
    results.append(card);
    status.textContent = result.error ? 'Failure recorded · ready for the next event' : 'Event complete · ready';
}

try {
    processor = await createProcessor('./classes.wasm');
    const response = await fetch('./cases.json');
    if (!response.ok) throw new Error(`Cannot load examples: HTTP ${response.status}`);
    const cases = await response.json();
    reset();
    document.querySelectorAll('button').forEach(button => button.disabled = false);
    form.addEventListener('submit', event => {
        event.preventDefault();
        const fields = new FormData(form);
        send({type: 'trade', symbol: String(fields.get('symbol')), qty: Number(fields.get('qty'))});
    });
    document.querySelector('#reset').addEventListener('click', reset);
    document.querySelector('#examples').addEventListener('click', () => {
        reset();
        cases.forEach(test => send(test.input, test.name));
    });
} catch (error) {
    status.textContent = `Cannot start: ${error.message}. Build the example and use a browser with WebAssembly GC.`;
    status.className = 'load-error';
}
