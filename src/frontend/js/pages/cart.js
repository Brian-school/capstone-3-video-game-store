import { cartCount, clear, getCart, refreshCart, removeItem, setQuantity, shortages } from '../cart.js';
import { isSecretCart, startEasterEgg } from '../easter-egg.js';
import { stockOf } from '../stock.js';
import { busy, emptyState, html, imageSrc, money } from '../ui.js';

const line = ({ product, quantity, lineTotal }) => {
  const stock = stockOf(product.productId);
  // Going down from more than is in stock jumps straight to what is available.
  const fewer = Math.min(quantity - 1, stock);
  return html`
  <li class="cart-line">
    <a href="#/product/${product.productId}"><img src="${imageSrc(product)}" alt=""></a>
    <div class="cart-info">
      <a href="#/product/${product.productId}">${product.name}</a>
      <span class="muted">${money(product.price)} each</span>
      <div class="stepper">
        <button type="button" data-set="${fewer}" data-id="${product.productId}" ${fewer < 1 && html`disabled`} aria-label="One fewer ${product.name}">−</button>
        <span>${quantity}</span>
        <button type="button" data-set="${quantity + 1}" data-id="${product.productId}" ${quantity >= stock && html`disabled`} aria-label="One more ${product.name}">+</button>
        <button class="link-button" type="button" data-remove="${product.productId}" aria-label="Remove ${product.name}">Remove</button>
      </div>
      ${quantity > stock && html`<p class="no-stock">${stock ? `Only ${stock} left. Lower the quantity to check out.` : 'Out of stock. Remove this to check out.'}</p>`}
    </div>
    <strong>${money(lineTotal)}</strong>
  </li>`;
};

function draw(root) {
  const { items, total } = getCart();
  if (!items.length) {
    root.innerHTML = html`<div class="page"><h1>Your Cart</h1>
      ${emptyState('Your cart is empty', 'Add something to play.', html`<a class="btn btn-primary" href="#/products">Shop All</a>`)}</div>`;
    return;
  }
  const count = cartCount();
  root.innerHTML = html`
    <div class="page">
      <h1>Your Cart</h1>
      <div class="split">
        <div class="panel">
          <ul class="cart-lines">${items.map(line)}</ul>
          <button class="link-button" type="button" data-clear>Clear cart</button>
        </div>
        <aside class="panel summary">
          <h2>Order Summary</h2>
          <p class="sum"><span>${count} ${count === 1 ? 'item' : 'items'}</span><strong>${money(total)}</strong></p>
          ${shortages().length
            ? html`<button class="btn btn-block" type="button" disabled>Checkout</button>
              <p class="no-stock small">There isn't enough stock for everything in your cart.</p>`
            : html`<a class="btn btn-primary btn-block" href="#/checkout" data-checkout>Checkout</a>`}
        </aside>
      </div>
    </div>`;
}

export async function show(root, { signal }) {
  await refreshCart();
  draw(root);
  window.addEventListener('stock-changed', () => draw(root), { signal });
  root.addEventListener('click', event => {
    const checkout = event.target.closest('[data-checkout]');
    if (checkout && isSecretCart()) {
      event.preventDefault();
      busy(checkout, startEasterEgg);
      return;
    }
    const button = event.target.closest('[data-set], [data-remove], [data-clear]');
    if (!button) return;
    const { set, id, remove } = button.dataset;
    busy(button, async () => {
      if (set) await setQuantity(Number(id), Number(set));
      else if (remove) await removeItem(Number(remove));
      else if (window.confirm('Remove everything from your cart?')) await clear();
      draw(root);
    });
  });
}
