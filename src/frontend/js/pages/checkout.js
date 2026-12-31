import { api } from '../api.js';
import { getCart, refreshCart, shortages } from '../cart.js';
import { isSecretCart, startEasterEgg } from '../easter-egg.js';
import { stockOf } from '../stock.js';
import { busy, emptyState, formValues, html, money, profileFields, setBlocked } from '../ui.js';

export async function show(root, { signal }) {
  const [profile] = await Promise.all([api.profile(), refreshCart()]);
  const { items, total } = getCart();
  if (!items.length) {
    root.innerHTML = html`<div class="page">${emptyState('Your cart is empty', 'Add something before checking out.',
      html`<a class="btn btn-primary" href="#/products">Shop All</a>`)}</div>`;
    return;
  }

  root.innerHTML = html`
    <div class="page">
      <h1>Checkout</h1>
      <form class="split">
        <div class="panel"><h2>Shipping Address</h2>
          <p class="muted">Changes here are saved to your account.</p>
          ${profileFields(profile)}</div>
        <aside class="panel summary">
          <h2>Order Summary</h2>
          <ul class="mini-lines">${items.map(i => html`<li><span>${i.quantity} × ${i.product.name}</span><span>${money(i.lineTotal)}</span></li>`)}</ul>
          <p class="sum"><span>Subtotal</span><strong>${money(total)}</strong></p>
          <p class="muted small">Shipping is calculated after you order and added to your total.</p>
          <div id="shortage" role="status"></div>
          <button class="btn btn-primary btn-block" id="place-order">Place Order</button>
          <p class="muted small">This is a demo store. No payment is collected.</p>
        </aside>
      </form>
    </div>`;

  const checkStock = () => {
    const short = shortages();
    root.querySelector('#shortage').innerHTML = short.length > 0 ? html`
      ${short.map(({ product, quantity }) => html`<p class="no-stock">${product.name}: you want ${quantity}, but ${stockOf(product.productId) || 'none'} left.</p>`)}
      <p><a href="#/cart">Update your cart</a></p>` : '';
    setBlocked(root.querySelector('#place-order'), short.length > 0);
  };
  window.addEventListener('stock-changed', checkStock, { signal });
  checkStock();

  root.querySelector('form').addEventListener('submit', event => {
    event.preventDefault();
    const form = event.currentTarget;
    busy(form, async () => {
      if (isSecretCart()) return startEasterEgg(); // in case this page was opened directly
      // The API copies the shipping address from the profile, so save that first.
      await api.updateProfile({ ...profile, ...formValues(form) });
      // Stock may have moved since the last poll, so look once more right before ordering.
      const latest = await refreshCart();
      checkStock();
      if (shortages().length) throw new Error('Some items just sold down. Update your cart to continue.');
      const order = await api.createOrder();
      // The API has no way to look an order up later, so keep what the confirmation needs.
      sessionStorage.setItem('vgs.lastOrder', JSON.stringify({
        ...order,
        subtotal: latest.total,
        items: latest.items.map(i => ({ name: i.product.name, quantity: i.quantity, lineTotal: i.lineTotal })),
      }));
      location.hash = '#/order';
      await refreshCart();
    });
  });
}
