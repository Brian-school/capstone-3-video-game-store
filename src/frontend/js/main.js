import { api, ApiError, getUser, isAdmin } from './api.js';
import { openSignIn } from './auth.js';
import { addItem, availableToAdd, cartCount, refreshCart } from './cart.js';
import { STOCK_POLL_MS } from './config.js';
import { busy, emptyState, html, icon, loading, syncAddButtons, toast } from './ui.js';
import * as home from './pages/home.js';
import * as products from './pages/products.js';
import * as product from './pages/product.js';
import * as cart from './pages/cart.js';
import * as checkout from './pages/checkout.js';
import * as order from './pages/order.js';
import * as account from './pages/account.js';
import * as admin from './pages/admin.js';

const main = document.getElementById('main');
const header = document.getElementById('site-header');
const footer = document.getElementById('site-footer');
const drawer = document.getElementById('menu-drawer');

/* ---------- header, menu and footer ---------- */

let categories = [];

const shopLinks = () => [
  ...categories.map(c => ({ href: `#/products?cat=${c.categoryId}`, text: c.name })),
  { href: '#/products?featured=1', text: 'Featured' },
  { href: '#/products?maxPrice=20', text: '$20 or Less' },
  { href: '#/products?maxPrice=0', text: 'Free to Play' },
];

const links = items => items.map(l => html`<a href="${l.href}">${l.text}</a>`);

function renderHeader() {
  const typed = header.querySelector('input')?.value ?? '';
  header.innerHTML = html`
    <div class="header-main">
      <button class="header-action" type="button" id="open-menu">${icon('menu')}<span>Menu</span></button>
      <a class="wordmark" href="#/" aria-label="VideoGameStore home">VideoGameStore</a>
      <form class="search" role="search">
        ${icon('search')}
        <input type="search" name="q" value="${typed}" placeholder="Search games, controllers &amp; more" aria-label="Search products">
      </form>
      <nav class="header-actions" aria-label="Account">
        ${isAdmin() && html`<a class="header-action" href="#/admin">${icon('admin')}<span>Admin</span></a>`}
        ${getUser()
          ? html`<a class="header-action" href="#/account">${icon('user')}<span class="username">${getUser().username}</span></a>`
          : html`<button class="header-action" type="button" id="sign-in">${icon('user')}<span>Sign In</span></button>`}
        <a class="header-action" href="#/cart">${icon('cart')}<span>Cart</span><b class="cart-count" id="cart-count"></b></a>
      </nav>
    </div>
    <nav class="category-bar" aria-label="Shop">
      <a href="#/products">Shop All</a>${links(shopLinks())}
    </nav>`;
  renderCartCount();
  markCurrentLink();
}

function renderCartCount() {
  const count = cartCount();
  const badge = document.getElementById('cart-count');
  badge.textContent = count || '';
  badge.hidden = !count;
}

function markCurrentLink() {
  const current = location.hash || '#/';
  header.querySelectorAll('.category-bar a').forEach(a => {
    if (a.getAttribute('href') === current) a.setAttribute('aria-current', 'page');
    else a.removeAttribute('aria-current');
  });
}

function renderDrawer() {
  drawer.innerHTML = html`
    <div class="drawer-head"><h2>Menu</h2>
      <button type="button" data-close aria-label="Close menu">${icon('close')}</button></div>
    <nav><h3>Shop</h3><a href="#/products">Shop All</a>${links(shopLinks())}
      <h3>Account</h3><a href="#/account">My Account</a><a href="#/cart">Cart</a>
      ${isAdmin() && html`<a href="#/admin">Manage Store</a>`}</nav>`;
}

function renderFooter() {
  footer.innerHTML = html`
    <div class="footer-inner">
      <div><span class="wordmark">VideoGameStore</span>
        <p>A student capstone project. Not affiliated with GameStop or any game publisher.</p></div>
      <nav aria-label="Shop links"><h2>Shop</h2>${links(shopLinks())}</nav>
      <nav aria-label="Account links"><h2>Account</h2><a href="#/account">My Account</a><a href="#/cart">Cart</a></nav>
    </div>`;
}

function renderChrome() {
  renderHeader();
  renderFooter();
}

async function loadCategories() {
  try {
    categories = await api.categories();
    renderChrome();
  } catch { /* the page itself reports that the server is unreachable */ }
}

header.addEventListener('click', event => {
  if (event.target.closest('#open-menu')) {
    renderDrawer();
    drawer.showModal();
  }
  if (event.target.closest('#sign-in')) openSignIn();
});

header.addEventListener('submit', event => {
  event.preventDefault();
  const q = new FormData(event.target).get('q').trim();
  location.hash = q ? `#/products?q=${encodeURIComponent(q)}` : '#/products';
});

drawer.addEventListener('click', event => {
  if (event.target === drawer || event.target.closest('a, [data-close]')) drawer.close();
});

/* ---------- routing ---------- */

const routes = {
  '': { page: home, title: 'Home' },
  products: { page: products, title: 'Shop' },
  product: { page: product, title: 'Product' },
  cart: { page: cart, title: 'Cart', signedIn: true },
  checkout: { page: checkout, title: 'Checkout', signedIn: true },
  order: { page: order, title: 'Order Placed', signedIn: true },
  account: { page: account, title: 'My Account', signedIn: true },
  admin: { page: admin, title: 'Manage Store', signedIn: true, admin: true },
};

let navigation = 0;
let leaving = new AbortController();

async function navigate() {
  const current = ++navigation;
  leaving.abort(); // removes the previous page's window listeners
  leaving = new AbortController();
  const { signal } = leaving;
  const [path, query] = location.hash.replace(/^#\/?/, '').split('?');
  const [name, id] = path.split('/');
  const route = Object.hasOwn(routes, name) ? routes[name] : null;

  document.title = `${route?.title ?? 'Page not found'} | VideoGameStore`;
  markCurrentLink();
  header.querySelector('.search input').value = new URLSearchParams(query).get('q') ?? '';
  window.scrollTo(0, 0);

  // A fresh element per visit, so a slow page can't draw over the one that replaced it.
  const root = document.createElement('div');
  root.innerHTML = loading();
  main.replaceChildren(root);

  const message = (title, text, action) => {
    root.innerHTML = html`<div class="page">${emptyState(title, text, action)}</div>`;
  };

  if (!route) {
    message('Page not found', "That page doesn't exist.", html`<a class="btn btn-primary" href="#/">Go Home</a>`);
    return;
  }
  if (route.signedIn && !getUser()) {
    message('Sign in to continue', 'You need an account to see this page.',
      html`<button class="btn btn-primary" type="button" data-sign-in>Sign In</button>`);
    openSignIn();
    return;
  }
  if (route.admin && !isAdmin()) {
    message('Admins only', 'Your account does not have access to this page.', html`<a class="btn btn-primary" href="#/">Go Home</a>`);
    return;
  }

  try {
    await route.page.show(root, { id, params: new URLSearchParams(query), signal });
  } catch (error) {
    if (current !== navigation) return;
    if (!(error instanceof ApiError)) console.error(error);
    const notFound = error.status === 404;
    message(notFound ? 'Not found' : 'This page failed to load',
      error instanceof ApiError ? error.message : 'Something went wrong. Please try again.',
      notFound ? html`<a class="btn btn-primary" href="#/products">Shop All</a>`
        : html`<button class="btn btn-primary" type="button" data-retry>Try Again</button>`);
  }
}

/* ---------- stock polling ---------- */

// Fetching products records their stock, which fires stock-changed if anything moved.
async function pollStock() {
  if (document.hidden) return;
  try {
    await api.products();
  } catch { /* try again on the next tick */ }
}

const polling = setInterval(pollStock, STOCK_POLL_MS);
window.addEventListener('store-closed', () => clearInterval(polling));
document.addEventListener('visibilitychange', pollStock);
window.addEventListener('stock-changed', syncAddButtons);
window.addEventListener('cart-changed', syncAddButtons);

/* ---------- page-wide events ---------- */

async function addToCart(productId, quantity) {
  const { stock, name } = await api.product(productId);
  if (quantity > availableToAdd(productId)) {
    throw new Error(`Only ${stock} of ${name} in stock, counting what's already in your cart.`);
  }
  await addItem(productId, quantity);
  toast(`${name} added to your cart.`, { link: { href: '#/cart', text: 'View cart' } });
}

main.addEventListener('click', event => {
  const add = event.target.closest('[data-add]');
  if (add) {
    const quantity = Number(main.querySelector('#quantity')?.value ?? 1);
    const run = () => busy(add, () => addToCart(Number(add.dataset.add), quantity));
    if (getUser()) run();
    else openSignIn(run);
  }
  if (event.target.closest('[data-sign-in]')) openSignIn();
  if (event.target.closest('[data-retry]')) {
    navigate();
    loadCategories();
  }
});

// Broken or missing product photos fall back to a placeholder.
document.addEventListener('error', event => {
  const img = event.target;
  if (img.tagName === 'IMG' && !img.dataset.fallback) {
    img.dataset.fallback = 'true';
    img.src = 'images/placeholder.svg';
  }
}, true);

document.getElementById('skip-link').addEventListener('click', () => main.focus());

window.addEventListener('hashchange', navigate);
window.addEventListener('cart-changed', renderCartCount);
window.addEventListener('categories-changed', loadCategories);
window.addEventListener('session-changed', () => {
  renderHeader();
  if (!getUser()) refreshCart();
  // Pages that depend on who is signed in need redrawing; shop pages do not.
  const name = location.hash.replace(/^#\/?/, '').split(/[/?]/)[0];
  if (routes[name]?.signedIn) navigate();
});

renderChrome();
loadCategories();
navigate();
refreshCart().catch(() => { /* the cart page shows its own error */ });
