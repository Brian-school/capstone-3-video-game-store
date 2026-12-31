// The latest stock level seen for each product, from any API response.
const levels = new Map();

export const stockOf = productId => levels.get(productId) ?? 0;

/** Remembers the stock of each product and announces it when something changed. */
export function recordStock(products) {
  let changed = false;
  for (const { productId, stock } of products) {
    const level = Math.max(0, stock);
    if (levels.get(productId) !== level) {
      levels.set(productId, level);
      changed = true;
    }
  }
  if (changed) window.dispatchEvent(new CustomEvent('stock-changed'));
}
