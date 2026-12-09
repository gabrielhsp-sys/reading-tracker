// Test affordance: a fake fetch that records every request and answers from a queue,
// so the real store.js runs under Node exactly as it does in the browser.

export const calls = [];
const replies = [];

/** Queues the next response: reply(201, { id: 1 }) or reply(204). */
export function reply(status, body) {
  replies.push({ status, body });
}

export function reset() {
  calls.length = 0;
  replies.length = 0;
}

export function installFetch() {
  globalThis.fetch = async (url, options = {}) => {
    calls.push({
      url,
      method: options.method || 'GET',
      body: options.body === undefined ? undefined : JSON.parse(options.body),
    });
    const next = replies.shift() || { status: 200, body: [] };
    const text = next.body === undefined ? '' : JSON.stringify(next.body);
    return {
      ok: next.status >= 200 && next.status < 300,
      status: next.status,
      text: async () => text,
    };
  };
}
