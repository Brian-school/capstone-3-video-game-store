import { api } from '../api.js';
import { availableToAdd, quantityInCart } from '../cart.js';
import { stockOf } from '../stock.js';
import { addButton, html, imageSrc, initCarousel, arrows, priceLabel, productCard } from '../ui.js';

export async function show(root, { id, signal }) {
  const product = await api.product(encodeURIComponent(id));
  const [categories, siblings] = await Promise.all([
    api.categories(),
    api.products({ cat: product.categoryId }),
  ]);
  const category = categories.find(c => c.categoryId === product.categoryId);
  const others = siblings.filter(p => p.productId !== product.productId);
  const related = [
    ...others.filter(p => p.subCategory === product.subCategory),
    ...others.filter(p => p.subCategory !== product.subCategory),
  ].slice(0, 12);

  document.title = `${product.name} | VideoGameStore`;
  root.innerHTML = html`
    <div class="page">
      <nav class="crumbs" aria-label="Breadcrumb">
        <a href="#/">Home</a> / <a href="#/products?cat=${product.categoryId}">${category?.name ?? 'Shop'}</a> / <span>${product.name}</span>
      </nav>
      <div class="detail">
        <div class="detail-photo"><img src="${imageSrc(product)}" alt="${product.name}"></div>
        <div>
          <h1>${product.name}</h1>
          ${product.subCategory && html`<p><a class="tag" href="#/products?cat=${product.categoryId}&amp;subCategory=${encodeURIComponent(product.subCategory)}">${product.subCategory}</a></p>`}
          <p class="detail-price">${priceLabel(product.price)}</p>
          <p>${product.description}</p>
          <p id="stock" role="status"></p>
          <div class="buy">
            <label class="field"><span>Quantity</span><select id="quantity"></select></label>
            ${addButton(product)}
          </div>
        </div>
      </div>
    </div>
    ${related.length > 0 && html`
      <section class="row" id="related">
        <div class="section-head"><h2>You May Also Like</h2>${arrows()}</div>
        <div class="track">${related.map(productCard)}</div>
      </section>`}`;

  const status = root.querySelector('#stock');
  const select = root.querySelector('#quantity');
  const update = () => {
    const stock = stockOf(product.productId);
    const inCart = quantityInCart(product.productId);
    const choices = Math.min(availableToAdd(product.productId), 10);
    const text = `${stock ? `${stock} in stock` : 'Out of stock'}${inCart ? ` (${inCart} in your cart)` : ''}`;
    if (status.textContent !== text) status.textContent = text;
    status.className = stock ? 'in-stock' : 'no-stock';
    select.closest('label').hidden = choices === 0;
    if (select.options.length !== choices) {
      const chosen = Math.min(Number(select.value) || 1, choices);
      select.innerHTML = html`${Array.from({ length: choices }, (_, i) => html`<option>${i + 1}</option>`)}`;
      if (choices) select.value = chosen;
    }
  };
  window.addEventListener('stock-changed', update, { signal });
  window.addEventListener('cart-changed', update, { signal });
  update();

  const section = root.querySelector('#related');
  if (section) initCarousel(section);
}
