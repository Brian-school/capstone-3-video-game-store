import { clear, getCart } from './cart.js';

// Checking out with exactly this in the cart, in any order, opens a hidden game instead of
// placing an order. Keyed by product id, so renaming a product doesn't break it.
const SECRET_CART = new Map([
  [1, 10], // The Legend of Zelda: Breath of the Wild
  [59, 10], // VR Headset Stand
  [38, 10], // Among Us
]);

export function isSecretCart() {
  const { items } = getCart();
  return items.length === SECRET_CART.size
    && items.every(({ product, quantity }) => SECRET_CART.get(product.productId) === quantity);
}

/** Clears the cart and swaps the whole store for the game. Only a reload brings the store back. */
export async function startEasterEgg() {
  // Load the game before clearing, so the cart isn't lost if the game can't be reached.
  const response = await fetch('after-hours.html');
  if (!response.ok) throw new Error('Something went wrong. Please try again.');
  const game = await response.text();
  await clear();

  window.dispatchEvent(new CustomEvent('store-closed')); // stops the stock polling in main.js
  // Replacing the document also removes the store's page and its navigation listeners, so the
  // Back button can't bring the store back. The address stays the same, so reloading does.
  document.open();
  document.write(game);
  document.close();
}
