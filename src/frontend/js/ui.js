import { availableToAdd } from './cart.js';
import { stockOf } from './stock.js';

/* ---------- templating: html`` escapes every interpolated value ---------- */

class SafeHtml {
  constructor(text) { this.text = text; }
  toString() { return this.text; }
}

const ESCAPES = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };

function render(value) {
  if (value === null || value === undefined || value === false) return '';
  if (value instanceof SafeHtml) return value.text;
  if (Array.isArray(value)) return value.map(render).join('');
  return String(value).replace(/[&<>"']/g, c => ESCAPES[c]);
}

export const html = (strings, ...values) =>
  new SafeHtml(strings.reduce((out, s, i) => out + render(values[i - 1]) + s));

/* ---------- icons ---------- */

const ICON_PATHS = {
  menu: 'M3 6h18M3 12h18M3 18h18',
  search: 'M10.5 17a6.5 6.5 0 1 0 0-13 6.5 6.5 0 0 0 0 13zM15.5 15.5 21 21',
  user: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4 21v-1c0-3 3.5-5 8-5s8 2 8 5v1z',
  cart: 'M2 3h3l3 12h10l3-9H6M9 20h.01M17 20h.01',
  admin: 'M4 7h10M18 7h2M4 17h2M10 17h10M16 9.5a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5zM8 19.5a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5z',
  left: 'M20 12H4M10 6l-6 6 6 6',
  right: 'M4 12h16M14 6l6 6-6 6',
  close: 'M5 5l14 14M19 5 5 19',
};

export const icon = name => html`<svg class="icon" viewBox="0 0 24 24" aria-hidden="true"><path d="${ICON_PATHS[name]}"/></svg>`;

/* ---------- formatting ---------- */

const usd = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' });
export const money = value => usd.format(value);
export const priceLabel = value => (Number(value) === 0 ? 'Free' : money(value));

export function imageSrc(product) {
  const file = product.imageUrl;
  if (!file) return 'images/placeholder.svg';
  return /^https?:\/\//i.test(file) ? file : `images/products/${encodeURIComponent(file)}`;
}

/* ---------- shared pieces ---------- */

export const productCard = product => html`
  <article class="card">
    ${product.featured && html`<span class="flag">Featured</span>`}
    <a class="card-link" href="#/product/${product.productId}">
      <span class="card-photo"><img src="${imageSrc(product)}" alt="" loading="lazy"></span>
      <span class="card-name">${product.name}</span>
    </a>
    <p class="card-genre">${product.subCategory}</p>
    <p class="card-price">${priceLabel(product.price)}</p>
    ${addButton(product)}
  </article>`;

const addLabel = productId => {
  if (stockOf(productId) === 0) return 'Out of Stock';
  return availableToAdd(productId) === 0 ? 'Max in Cart' : 'Add to Cart';
};

export const addButton = ({ productId, name }) => {
  const label = addLabel(productId);
  const blocked = availableToAdd(productId) === 0;
  return html`<button class="btn btn-primary" type="button" data-add="${productId}" data-name="${name}"
    data-blocked="${blocked}" ${blocked && html`disabled`} aria-label="${label}: ${name}">${label}</button>`;
};

/** Brings every Add to Cart button on the page in line with the current stock and cart. */
export function syncAddButtons() {
  document.querySelectorAll('[data-add]').forEach(button => {
    const id = Number(button.dataset.add);
    button.textContent = addLabel(id);
    button.setAttribute('aria-label', `${addLabel(id)}: ${button.dataset.name}`);
    setBlocked(button, availableToAdd(id) === 0);
  });
}

/** Disables a button for as long as `blocked` holds, even once a busy() call on it ends. */
export function setBlocked(button, blocked) {
  button.dataset.blocked = blocked;
  button.disabled = blocked || 'busy' in button.dataset;
}

export const arrows = () => html`
  <div class="arrows">
    <button type="button" data-scroll="-1" aria-label="Scroll left">${icon('left')}</button>
    <button type="button" data-scroll="1" aria-label="Scroll right">${icon('right')}</button>
  </div>`;

/** Wires the arrow buttons in `section` to its `.track`. */
export function initCarousel(section) {
  const track = section.querySelector('.track');
  const buttons = [...section.querySelectorAll('[data-scroll]')];
  const update = () => {
    const end = track.scrollWidth - track.clientWidth;
    buttons[0].disabled = track.scrollLeft <= 4;
    buttons[1].disabled = track.scrollLeft >= end - 4;
  };
  buttons.forEach(button => button.addEventListener('click', () => {
    track.scrollBy({ left: Number(button.dataset.scroll) * track.clientWidth * 0.8, behavior: 'smooth' });
  }));
  track.addEventListener('scroll', update, { passive: true });
  new ResizeObserver(update).observe(track);
  update();
  return update;
}

export const loading = () => html`<div class="page"><p class="notice" role="status">Loading…</p></div>`;

export const emptyState = (title, text, action) => html`
  <div class="notice">
    <h2>${title}</h2>
    <p>${text}</p>
    ${action}
  </div>`;

export function toast(message, { error = false, link } = {}) {
  const el = document.createElement('div');
  el.className = error ? 'toast toast-error' : 'toast';
  el.innerHTML = html`<span>${message}</span>${link && html`<a href="${link.href}">${link.text}</a>`}`;
  // An open modal covers the page, so show the message inside it.
  const host = document.querySelector('dialog.modal[open]');
  if (host) {
    el.classList.add('toast-inline');
    el.setAttribute('role', 'alert');
    host.querySelectorAll('.toast-inline').forEach(old => old.remove());
    host.append(el);
  } else {
    document.getElementById('toasts').append(el);
  }
  setTimeout(() => el.remove(), 5000);
}

/** Disables a form or button while `action` runs and shows any error it throws. */
export async function busy(el, action) {
  const controls = el.matches('form') ? [...el.querySelectorAll('button')] : [el];
  controls.forEach(c => { c.dataset.busy = ''; c.disabled = true; });
  try {
    return await action();
  } catch (error) {
    toast(error.message, { error: true });
  } finally {
    controls.forEach(c => { delete c.dataset.busy; c.disabled = c.dataset.blocked === 'true'; });
  }
}

export const field = (name, label, value = '', attrs = html``) => html`
  <label class="field"><span>${label}</span><input name="${name}" value="${value}" ${attrs}></label>`;

export const formValues = form =>
  Object.fromEntries([...new FormData(form)].map(([k, v]) => [k, v.trim()]));

export const profileFields = profile => html`
  <div class="form-grid">
    ${field('firstName', 'First name', profile.firstName, html`maxlength="50" autocomplete="given-name" required`)}
    ${field('lastName', 'Last name', profile.lastName, html`maxlength="50" autocomplete="family-name" required`)}
    ${field('email', 'Email', profile.email, html`type="email" maxlength="200" autocomplete="email" required`)}
    ${field('phone', 'Phone', profile.phone, html`type="tel" maxlength="20" autocomplete="tel"`)}
    <div class="wide">${field('address', 'Street address', profile.address, html`maxlength="100" autocomplete="street-address" required`)}</div>
    ${field('city', 'City', profile.city, html`maxlength="50" autocomplete="address-level2" required`)}
    ${field('state', 'State', profile.state, html`maxlength="50" autocomplete="address-level1" required`)}
    ${field('zip', 'ZIP code', profile.zip, html`maxlength="20" autocomplete="postal-code" required`)}
  </div>`;
