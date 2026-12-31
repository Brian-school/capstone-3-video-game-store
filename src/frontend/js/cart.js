import { api, getUser } from './api.js';
import { recordStock, stockOf } from './stock.js';

let cart = { items: [], total: 0 };

function apply(response) {
  // The API returns items as a map keyed by product id. Removed items stay in it with
  // quantity 0 (see removeItem), so they are filtered out here.
  const items = Object.values(response?.items ?? {}).filter(item => item.quantity > 0);
  cart = { items, total: response?.total ?? 0 };
  recordStock(items.map(item => item.product));
  window.dispatchEvent(new CustomEvent('cart-changed'));
  return cart;
}

export const getCart = () => cart;
export const cartCount = () => cart.items.reduce((sum, item) => sum + item.quantity, 0);
export const quantityInCart = productId =>
  cart.items.find(item => item.product.productId === productId)?.quantity ?? 0;

/** How many more of a product can still be added to the cart. */
export const availableToAdd = productId => Math.max(0, stockOf(productId) - quantityInCart(productId));

/** Cart items that ask for more than is in stock. */
export const shortages = () => cart.items.filter(item => item.quantity > stockOf(item.product.productId));

export async function refreshCart() {
  return apply(getUser() ? await api.cart() : null);
}

// The API answers 400 when a cart change asks for more than it has in stock.
async function change(request) {
  try {
    return apply(await request);
  } catch (error) {
    if (error.status === 400) throw new Error("There isn't enough in stock for that.");
    throw error;
  }
}

export async function addItem(productId, quantity = 1) {
  await change(api.addToCart(productId)); // the API adds one at a time
  return quantity === 1 ? cart : setQuantity(productId, quantityInCart(productId) + quantity - 1);
}

export async function setQuantity(productId, quantity) {
  return change(api.setCartQuantity(productId, quantity));
}

// The API can only clear the whole cart, not delete one item, so a removed item is set to
// quantity 0. Removing the last visible item clears the cart for real.
export async function removeItem(productId) {
  const others = cart.items.some(item => item.product.productId !== productId);
  return others ? setQuantity(productId, 0) : clear();
}

export async function clear() {
  return apply(await api.clearCart());
}
