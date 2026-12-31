import { API_BASE_URL } from './config.js';
import { recordStock } from './stock.js';

const SESSION_KEY = 'vgs.session';

export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

/* ---------- session ---------- */

function readSession() {
  try {
    return JSON.parse(localStorage.getItem(SESSION_KEY));
  } catch {
    return null;
  }
}

let session = readSession();

export const getUser = () => session?.user ?? null;
export const isAdmin = () => !!session?.user?.authorities?.some(a => a.name === 'ROLE_ADMIN');

export function setSession(next) {
  session = next;
  if (next) localStorage.setItem(SESSION_KEY, JSON.stringify(next));
  else localStorage.removeItem(SESSION_KEY);
  window.dispatchEvent(new CustomEvent('session-changed'));
}

/* ---------- requests ---------- */

async function request(method, path, body) {
  const headers = {};
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (session?.token) headers.Authorization = `Bearer ${session.token}`;

  let response;
  try {
    response = await fetch(API_BASE_URL + path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, `Can't reach the store server at ${API_BASE_URL}. Check that the backend is running.`);
  }

  if (!response.ok) {
    // An expired or invalid token: drop it so the user can sign in again.
    if (response.status === 401 && path !== '/login' && session) {
      setSession(null);
      throw new ApiError(401, 'Your session has expired. Please sign in again.');
    }
    const messages = {
      401: 'Please sign in to continue.',
      403: "You don't have permission to do that.",
      404: "We couldn't find what you were looking for.",
    };
    throw new ApiError(response.status, messages[response.status] ?? 'Something went wrong on the server. Please try again.');
  }

  const text = await response.text();
  return text ? JSON.parse(text) : null;
}

function queryString(params) {
  const qs = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== '') qs.set(key, value);
  }
  const text = qs.toString();
  return text ? `?${text}` : '';
}

async function withStock(response) {
  const result = await response;
  recordStock([result].flat());
  return result;
}

export const api = {
  login: (username, password) => request('POST', '/login', { username, password }),
  // New accounts are always regular users; admins are set up in the database.
  register: (username, password, confirmPassword) =>
    request('POST', '/register', { username, password, confirmPassword, role: 'USER' }),

  categories: () => request('GET', '/categories'),
  createCategory: category => request('POST', '/categories', category),
  updateCategory: (id, category) => request('PUT', `/categories/${id}`, category),
  deleteCategory: id => request('DELETE', `/categories/${id}`),

  products: ({ cat, minPrice, maxPrice, subCategory } = {}) =>
    withStock(request('GET', `/products${queryString({ cat, minPrice, maxPrice, subCategory })}`)),
  product: id => withStock(request('GET', `/products/${id}`)),
  createProduct: product => request('POST', '/products', product),
  updateProduct: (id, product) => request('PUT', `/products/${id}`, product),
  deleteProduct: id => request('DELETE', `/products/${id}`),

  cart: () => request('GET', '/cart'),
  addToCart: productId => request('POST', `/cart/products/${productId}`),
  setCartQuantity: (productId, quantity) => request('PUT', `/cart/products/${productId}`, { quantity }),
  clearCart: () => request('DELETE', '/cart'),

  profile: () => request('GET', '/profile'),
  updateProfile: profile => request('PUT', '/profile', profile),

  createOrder: () => request('POST', '/orders'),
};
