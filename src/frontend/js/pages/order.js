import { getUser } from '../api.js';
import { emptyState, html, money } from '../ui.js';

export function show(root) {
  const order = JSON.parse(sessionStorage.getItem('vgs.lastOrder'));
  if (!order || order.userId !== getUser().id) {
    root.innerHTML = html`<div class="page">${emptyState('No recent order', 'Orders you place will be confirmed here.',
      html`<a class="btn btn-primary" href="#/products">Shop All</a>`)}</div>`;
    return;
  }
  root.innerHTML = html`
    <div class="page narrow">
      <h1>Order Placed</h1>
      <div class="panel">
        <p>Your order number is <strong>${order.orderId}</strong>.</p>
        <h2>Shipping To</h2>
        <p>${order.address}<br>${order.city}, ${order.state} ${order.zip}</p>
        <h2>Items</h2>
        <ul class="mini-lines">${order.items.map(i => html`<li><span>${i.quantity} × ${i.name}</span><span>${money(i.lineTotal)}</span></li>`)}</ul>
        <ul class="mini-lines">
          <li><span>Subtotal</span><span>${money(order.subtotal)}</span></li>
          <li><span>Shipping</span><span>${money(order.shippingAmount)}</span></li>
        </ul>
        <p class="sum"><span>Total</span><strong>${money(order.subtotal + order.shippingAmount)}</strong></p>
        <a class="btn btn-primary" href="#/products">Keep Shopping</a>
      </div>
    </div>`;
}
