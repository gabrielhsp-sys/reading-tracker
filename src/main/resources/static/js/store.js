// store.js — the ONLY module that talks to the data.
//
// Delivery 2: every function calls the Spring Boot REST API with fetch. The function names,
// the record shapes (those of seed.json) and the error format are the same as in Delivery 1,
// so the rest of the frontend did not change.
//
// On failure the functions throw a StoreError with the API error body:
//   { status, message, errors: [{ field, message }] }
//   400 validation failed · 404 not found · 409 conflict (linked author, duplicate name).

import { STR } from './strings.js';

const API = '/api';

export class StoreError extends Error {
  constructor(status, message, errors = []) {
    super(message);
    this.name = 'StoreError';
    this.status = status;
    this.errors = errors;
  }

  toJSON() {
    return { status: this.status, message: this.message, errors: this.errors };
  }
}

/** Sends one request and returns the parsed JSON body (or null for 204 No Content). */
async function request(method, path, body) {
  const options = { method, headers: { Accept: 'application/json' } };
  if (body !== undefined) {
    options.headers['Content-Type'] = 'application/json';
    options.body = JSON.stringify(body);
  }

  let response;
  try {
    response = await fetch(`${API}${path}`, options);
  } catch {
    // Server down or no network: status 0, so the interface shows a general message.
    throw new StoreError(0, STR.text.loadFailed);
  }

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = null;
    }
  }

  if (!response.ok) {
    throw new StoreError(
      data && data.status ? data.status : response.status,
      data && data.message ? data.message : STR.text.unexpected,
      data && Array.isArray(data.errors) ? data.errors : [],
    );
  }
  return data;
}

/** Empty values become null; anything else is sent as a number (the API reads numbers). */
const num = (v) => (v === null || v === undefined || v === '' ? null : Number(v));

const get = (path) => request('GET', path);
const post = (path, body) => request('POST', path, body);
const put = (path, body) => request('PUT', path, body);
const del = (path) => request('DELETE', path);

/** Checks that the API answers (the backend loads the seed itself on its first run). */
export async function initStore() {
  await get('/countries');
}

/** FR-07: the server deletes all data and loads seed.json again. */
export async function resetData() {
  await post('/reset');
}

// ---------------------------------------------------------------------------
// Countries (fixed list) and themes
// ---------------------------------------------------------------------------

export async function getCountries() {
  return get('/countries');
}

export async function getThemes() {
  return get('/themes');
}

export async function saveTheme(theme) {
  return post('/themes', { name: theme.name });
}

// ---------------------------------------------------------------------------
// Authors
// ---------------------------------------------------------------------------

export async function getAuthors() {
  return get('/authors');
}

export async function getAuthor(id) {
  return get(`/authors/${id}`);
}

export async function saveAuthor(author) {
  const body = {
    name: author.name,
    countryId: num(author.countryId),
    birthDate: author.birthDate || null,
    deathDate: author.deathDate || null,
  };
  return author.id == null ? post('/authors', body) : put(`/authors/${author.id}`, body);
}

export async function deleteAuthor(id) {
  await del(`/authors/${id}`);
}

// ---------------------------------------------------------------------------
// Books
// ---------------------------------------------------------------------------

export async function getBooks() {
  return get('/books');
}

export async function getBook(id) {
  return get(`/books/${id}`);
}

export async function saveBook(book) {
  const body = {
    title: book.title,
    authorIds: (book.authorIds || []).map(Number),
    publicationYear: num(book.publicationYear),
    form: book.form || null,
    mode: book.mode || null,
    content: book.content || null,
    themeIds: (book.themeIds || []).map(Number),
  };
  return book.id == null ? post('/books', body) : put(`/books/${book.id}`, body);
}

/** Deletes a book; the server also deletes its readings. */
export async function deleteBook(id) {
  await del(`/books/${id}`);
}

// ---------------------------------------------------------------------------
// Readings
// ---------------------------------------------------------------------------

export async function getReadings() {
  return get('/readings');
}

export async function getBookReadings(bookId) {
  return get(`/books/${bookId}/readings`);
}

export async function getReading(id) {
  return get(`/readings/${id}`);
}

export async function saveReading(reading) {
  const body = {
    status: reading.status,
    yearRead: num(reading.yearRead),
    grade: num(reading.grade),
    recommendedBy: reading.recommendedBy || null,
    priority: reading.priority || null,
    notes: reading.notes || null,
  };
  return reading.id == null
    ? post(`/books/${reading.bookId}/readings`, body)
    : put(`/readings/${reading.id}`, body);
}

export async function deleteReading(id) {
  await del(`/readings/${id}`);
}
