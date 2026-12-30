'use strict';

const TOKEN_KEY = 'prism.adminToken';
const VIEWS = {requests: loadRequests, usage: async () => {}, cache: loadCache};
const $ = id => document.getElementById(id);

function el(tag, text, className) {
  const node = document.createElement(tag);
  if (text !== undefined && text !== null) node.textContent = text;
  if (className) node.className = className;
  return node;
}

function metricCards(entries) {
  return entries.map(([name, value]) => {
    const card = el('div', name, 'card');
    card.append(el('strong', value));
    return card;
  });
}

const label = value => String(value).replaceAll('_', ' ').replace(/^./, c => c.toUpperCase());
const count = value => Number(value).toLocaleString();
const usd = value => `$${Number(value).toFixed(6)}`;

async function api(path) {
  const response = await fetch('/admin' + path, {
    headers: {'X-Prism-Admin-Token': sessionStorage.getItem(TOKEN_KEY) || ''}
  });
  const data = await response.json().catch(() => ({}));
  if (response.status === 401) {
    signOut('The admin token is missing or invalid.');
    throw new Error('Please sign in.');
  }
  if (!response.ok) {
    const reference = response.headers.get('X-Correlation-Id');
    throw new Error(`${data.error?.message || 'Request failed.'}${reference ? ` (Reference: ${reference})` : ''}`);
  }
  return data;
}

function showError(text) {
  $('message').textContent = text || '';
  $('message').hidden = !text;
}

async function run(button, action) {
  showError();
  if (button) button.disabled = true;
  try {
    await action();
  } catch (error) {
    showError(error.message);
  } finally {
    if (button) button.disabled = false;
  }
}

function signOut(reason) {
  sessionStorage.removeItem(TOKEN_KEY);
  $('request-rows').replaceChildren();
  $('usage-metrics').replaceChildren();
  $('app').hidden = true;
  $('login').hidden = false;
  $('login-error').textContent = reason || '';
  $('token').value = '';
  $('token').focus();
}

function requestRow(entry) {
  const row = el('tr');
  const succeeded = entry.status === 'ok' || entry.status === 'cache_hit';
  const status = el('td');
  status.append(el('span', label(entry.status), succeeded ? 'badge' : 'badge failed'));
  row.append(
    el('td', new Date(entry.createdAt).toLocaleString()),
    el('td', entry.virtualKey),
    el('td', entry.requestedModel),
    el('td', entry.resolvedModel || '–'),
    status,
    el('td', count(entry.promptTokens + entry.completionTokens)),
    el('td', usd(entry.costUsd)),
    el('td', `${count(entry.latencyMs)} ms`),
    el('td', entry.fallbackUsed ? 'Yes' : 'No'));
  return row;
}

async function loadRequests() {
  const key = $('requests-key').value.trim();
  const entries = await api(`/logs?limit=100${key ? `&key=${encodeURIComponent(key)}` : ''}`);
  $('request-rows').replaceChildren(...entries.map(requestRow));
  $('requests-empty').hidden = entries.length > 0;
}

async function loadUsage() {
  $('usage-metrics').replaceChildren();
  const usage = await api(`/usage?key=${encodeURIComponent($('usage-key').value.trim())}`);
  $('usage-metrics').replaceChildren(...metricCards([
    ['Requests', count(usage.requests)], ['Cache hits', count(usage.cache_hits)],
    ['Prompt tokens', count(usage.prompt_tokens)], ['Completion tokens', count(usage.completion_tokens)],
    ['Spend', usd(usage.cost_usd)]
  ]));
}

async function loadCache() {
  const stats = await api('/cache/stats');
  $('cache-metrics').replaceChildren(...metricCards([
    ['Hits', count(stats.hits)], ['Misses', count(stats.misses)], ['Hit rate', `${(100 * stats.hit_rate).toFixed(1)}%`]
  ]));
}

function showView(name) {
  document.querySelectorAll('[data-view]').forEach(b => b.classList.toggle('active', b.dataset.view === name));
  Object.keys(VIEWS).forEach(view => { $(`view-${view}`).hidden = view !== name; });
  return run(null, VIEWS[name]);
}

async function start() {
  await api('/cache/stats');
  $('login').hidden = true;
  $('app').hidden = false;
  await showView('requests');
}

$('login-form').addEventListener('submit', event => {
  event.preventDefault();
  sessionStorage.setItem(TOKEN_KEY, $('token').value.trim());
  $('login-error').textContent = '';
  start().catch(error => { if (!$('login-error').textContent) $('login-error').textContent = error.message; });
});
$('logout').addEventListener('click', () => signOut());
$('requests-form').addEventListener('submit', event => {
  event.preventDefault();
  run(event.submitter, loadRequests);
});
$('usage-form').addEventListener('submit', event => {
  event.preventDefault();
  run(event.submitter, loadUsage);
});
document.querySelectorAll('[data-view]').forEach(b => b.addEventListener('click', () => showView(b.dataset.view)));

if (sessionStorage.getItem(TOKEN_KEY)) {
  start().catch(error => { if ($('login').hidden) signOut(error.message); });
} else {
  signOut();
}
