import { api, getUser, isAdmin, setSession } from '../api.js';
import { busy, formValues, html, profileFields, toast } from '../ui.js';

export async function show(root) {
  const profile = await api.profile();
  root.innerHTML = html`
    <div class="page narrow">
      <div class="title-row"><h1>My Account</h1>
        <div>${isAdmin() && html`<a class="btn" href="#/admin">Manage Store</a>`}
          <button class="btn" type="button" id="sign-out">Sign Out</button></div></div>
      <form class="panel">
        <h2>Profile</h2>
        <p class="muted">Signed in as ${getUser().username}. Orders ship to this address.</p>
        ${profileFields(profile)}
        <button class="btn btn-primary">Save Changes</button>
      </form>
    </div>`;

  root.querySelector('form').addEventListener('submit', event => {
    event.preventDefault();
    const form = event.currentTarget;
    busy(form, async () => {
      await api.updateProfile({ ...profile, ...formValues(form) });
      toast('Profile saved.');
    });
  });
  root.querySelector('#sign-out').addEventListener('click', () => {
    sessionStorage.removeItem('vgs.lastOrder');
    location.hash = '#/';
    setSession(null);
  });
}
