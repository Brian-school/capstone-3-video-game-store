import { api, getUser, setSession } from './api.js';
import { refreshCart } from './cart.js';
import { busy, field, formValues, html, icon, toast } from './ui.js';

const dialog = document.getElementById('auth-dialog');
let afterSignIn = null;

function show(mode) {
  const registering = mode === 'register';
  dialog.innerHTML = html`
    <button class="modal-close" type="button" data-close aria-label="Close">${icon('close')}</button>
    <h2 id="auth-title">${registering ? 'Create Account' : 'Sign In'}</h2>
    <p class="muted">${registering ? 'Pick a username and password to get started.' : 'Sign in to add to your cart and check out.'}</p>
    <form>
      ${field('username', 'Username', '', html`maxlength="50" autocomplete="username" required autofocus`)}
      ${field('password', 'Password', '', html`type="password" autocomplete="${registering ? 'new-password' : 'current-password'}" required`)}
      ${registering && field('confirmPassword', 'Confirm password', '', html`type="password" autocomplete="new-password" required`)}
      <button class="btn btn-primary btn-block">${registering ? 'Create Account' : 'Sign In'}</button>
    </form>
    <button class="link-button" type="button" data-mode="${registering ? 'login' : 'register'}">
      ${registering ? 'Already have an account? Sign in' : 'New here? Create an account'}
    </button>`;

  dialog.querySelector('form').addEventListener('submit', event => {
    event.preventDefault();
    const form = event.currentTarget;
    const { username } = formValues(form);
    // Passwords are sent exactly as typed, without trimming.
    const password = form.elements.password.value;
    busy(form, () => (registering
      ? register(username, password, form.elements.confirmPassword.value)
      : login(username, password)));
  });
}

async function login(username, password) {
  try {
    const { token, user } = await api.login(username, password);
    setSession({ token, user });
  } catch (error) {
    if (error.status === 401) throw new Error('That username or password is incorrect.');
    throw error;
  }
  const next = afterSignIn;
  dialog.close();
  toast(`Welcome, ${getUser().username}!`);
  await refreshCart();
  await next?.();
}

async function register(username, password, confirmPassword) {
  if (password !== confirmPassword) throw new Error("Those passwords don't match.");
  try {
    await api.register(username, password, confirmPassword);
  } catch (error) {
    if (error.status === 400) throw new Error('That username is already taken.');
    throw error;
  }
  await login(username, password);
}

dialog.addEventListener('click', event => {
  if (event.target === dialog || event.target.closest('[data-close]')) dialog.close();
  const mode = event.target.closest('[data-mode]')?.dataset.mode;
  if (mode) show(mode);
});
dialog.addEventListener('close', () => { afterSignIn = null; });

/** Opens the sign-in dialog; `next` runs once the user has signed in. */
export function openSignIn(next) {
  if (dialog.open) return;
  show('login');
  afterSignIn = next ?? null;
  dialog.showModal();
}
