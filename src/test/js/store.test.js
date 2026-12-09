import { test, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import { installFetch, reply, reset, calls } from './helpers.js';

installFetch();
const store = await import('../../main/resources/static/js/store.js');

beforeEach(reset);

const last = () => calls[calls.length - 1];

async function rejectsWith(promise, status) {
  try { await promise; } catch (e) {
    assert.equal(e.status, status, e.message);
    assert.ok(Array.isArray(e.errors));
    return e;
  }
  assert.fail(`expected status ${status}`);
}

test('lists call the REST endpoints with relative URLs', async () => {
  await store.getAuthors();
  await store.getBooks();
  await store.getReadings();
  await store.getThemes();
  await store.getCountries();
  await store.getBookReadings(7);
  assert.deepEqual(calls.map((c) => `${c.method} ${c.url}`), [
    'GET /api/authors', 'GET /api/books', 'GET /api/readings', 'GET /api/themes',
    'GET /api/countries', 'GET /api/books/7/readings',
  ]);
});

test('save creates with POST when there is no id and updates with PUT otherwise', async () => {
  reply(201, { id: 5, name: 'Ursula K. Le Guin' });
  const created = await store.saveAuthor({ name: 'Ursula K. Le Guin', countryId: '' });
  assert.equal(created.id, 5);
  assert.deepEqual(last(), {
    url: '/api/authors', method: 'POST',
    body: { name: 'Ursula K. Le Guin', countryId: null, birthDate: null, deathDate: null },
  });

  reply(200, { id: 5 });
  await store.saveBook({ id: 5, title: 'T', authorIds: [1], publicationYear: -429 });
  assert.equal(last().method, 'PUT');
  assert.equal(last().url, '/api/books/5');
  assert.equal(last().body.publicationYear, -429);
});

test('a new reading is posted under its book; an existing one is put by id', async () => {
  reply(201, { id: 9 });
  await store.saveReading({ bookId: 3, status: 'Want to read', priority: 'High' });
  assert.equal(last().url, '/api/books/3/readings');
  assert.equal(last().method, 'POST');
  assert.equal(last().body.priority, 'High');
  assert.equal(last().body.yearRead, null);

  reply(200, { id: 9 });
  await store.saveReading({ id: 9, bookId: 3, status: 'Read', yearRead: 2026, grade: 8.5 });
  assert.equal(last().url, '/api/readings/9');
  assert.equal(last().method, 'PUT');
});

test('deletes and reset use DELETE and POST and accept 204 No Content', async () => {
  reply(204);
  await store.deleteBook(4);
  assert.deepEqual([last().method, last().url], ['DELETE', '/api/books/4']);
  reply(204);
  await store.resetData();
  assert.deepEqual([last().method, last().url], ['POST', '/api/reset']);
});

test('a 400 response becomes a StoreError with the field messages', async () => {
  reply(400, {
    status: 400, message: 'Validation failed',
    errors: [{ field: 'yearRead', message: 'Year read is required when status is Read' }],
  });
  const e = await rejectsWith(store.saveReading({ bookId: 1, status: 'Read' }), 400);
  assert.equal(e.errors[0].field, 'yearRead');
});

test('409 and 404 keep the server message and an empty error list', async () => {
  reply(409, { status: 409, message: 'Author is linked to 2 books: Crime and Punishment, The Idiot', errors: [] });
  const e = await rejectsWith(store.deleteAuthor(27), 409);
  assert.match(e.message, /linked to 2 books/);
  reply(404, { status: 404, message: 'Book not found', errors: [] });
  await rejectsWith(store.getBook(999), 404);
});

test('a server that cannot be reached gives status 0', async () => {
  const original = globalThis.fetch;
  globalThis.fetch = async () => { throw new TypeError('Failed to fetch'); };
  try {
    await rejectsWith(store.getBooks(), 0);
  } finally {
    globalThis.fetch = original;
  }
});
