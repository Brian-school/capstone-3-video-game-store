import { api } from '../api.js';
import { arrows, html, imageSrc, initCarousel, priceLabel, productCard } from '../ui.js';

const byPrice = (a, b) => a.price - b.price;

const photos = products => products.map(p => html`<img src="${imageSrc(p)}" alt="">`);

const promo = ({ href, badge, title, text, items, red }) => html`
  <a class="promo ${red && 'promo-red'}" href="${href}">
    <span class="pill">${badge}</span>
    <strong>${title}</strong>
    <span>${text}</span>
    <span class="promo-photos">${photos(items)}</span>
  </a>`;

const dropCard = product => html`
  <a class="drop" href="#/product/${product.productId}">
    <span class="pill">${priceLabel(product.price)}</span>
    <strong>${product.name}</strong>
    <img src="${imageSrc(product)}" alt="" loading="lazy">
  </a>`;

export async function show(root) {
  const [products, categories] = await Promise.all([api.products(), api.categories()]);
  const featured = products.filter(p => p.featured);
  const free = products.filter(p => p.price === 0);
  const budget = products.filter(p => p.price > 0 && p.price <= 20);
  const spotlight = (featured.length >= 6 ? featured : products).slice(0, 6);

  const tabs = categories
    .map(c => ({ name: c.name, id: c.categoryId, items: products.filter(p => p.categoryId === c.categoryId) }))
    .filter(tab => tab.items.length);

  const promos = [
    ...tabs.map(tab => ({
      href: `#/products?cat=${tab.id}`,
      badge: `${tab.items.length} products`,
      title: tab.name,
      text: categories.find(c => c.categoryId === tab.id).description,
      items: tab.items.slice(0, 3),
    })),
    free.length && {
      href: '#/products?maxPrice=0', badge: 'Free to play', title: 'Pay Nothing, Play Now',
      text: 'PC games that cost $0.', items: free.slice(0, 3),
    },
  ].filter(Boolean).slice(0, 4);

  root.innerHTML = html`
    <a class="strip" href="#/products?featured=1">Shop Featured Games &amp; Accessories</a>
    <section class="hero">
      <div class="hero-photos">${photos(spotlight.slice(0, 3))}</div>
      <div class="hero-copy"><h1>Find Your Next Game</h1><a class="btn btn-primary" href="#/products">Shop All</a></div>
      <div class="hero-photos">${photos(spotlight.slice(3, 6))}</div>
    </section>

    <section class="promos" aria-label="Shop by category">
      ${promos.map((p, i) => promo({ ...p, red: i === 0 }))}
    </section>

    ${featured.length > 0 && html`
      <section class="drops" data-carousel>
        <div class="section-head"><h2>Featured. <span>Our top picks right now.</span></h2>${arrows()}</div>
        <div class="track">${featured.map(dropCard)}</div>
      </section>`}

    ${tabs.length > 0 && html`
      <section class="row" id="favorites">
        <h2>Find Your Next Favorite</h2>
        <p class="muted">Explore every corner of the store.</p>
        <div class="section-head">
          <div class="tabs" role="group" aria-label="Category">
            ${tabs.map((t, i) => html`<button type="button" data-tab="${i}" aria-pressed="${i === 0}">${t.name}</button>`)}
          </div>${arrows()}
        </div>
        <div class="track"></div>
        <a class="view-more"></a>
      </section>`}

    ${budget.length > 0 && html`
      <section class="row" data-carousel>
        <div class="section-head"><h2>Big Fun. $20 or Less.</h2>${arrows()}</div>
        <div class="track">${budget.sort(byPrice).map(productCard)}</div>
        <a class="view-more" href="#/products?maxPrice=20">View More $20 or Less ›</a>
      </section>`}`;

  root.querySelectorAll('[data-carousel]').forEach(initCarousel);

  const favorites = root.querySelector('#favorites');
  if (!favorites) return;
  const track = favorites.querySelector('.track');
  const more = favorites.querySelector('.view-more');
  const updateArrows = initCarousel(favorites);

  const selectTab = index => {
    const tab = tabs[index];
    favorites.querySelectorAll('[data-tab]').forEach((b, i) => b.setAttribute('aria-pressed', i === index));
    track.innerHTML = html`${tab.items.slice(0, 14).map(productCard)}`;
    track.scrollLeft = 0;
    more.href = `#/products?cat=${tab.id}`;
    more.textContent = `View More ${tab.name} ›`;
    updateArrows();
  };
  favorites.querySelector('.tabs').addEventListener('click', event => {
    const button = event.target.closest('[data-tab]');
    if (button) selectTab(Number(button.dataset.tab));
  });
  selectTab(0);
}
