import { api } from '../api.js';
import { emptyState, field, formValues, html, productCard } from '../ui.js';

const SORTS = {
  '': { label: 'Featured first', compare: (a, b) => b.featured - a.featured },
  low: { label: 'Price: low to high', compare: (a, b) => a.price - b.price },
  high: { label: 'Price: high to low', compare: (a, b) => b.price - a.price },
  name: { label: 'Name: A to Z', compare: (a, b) => a.name.localeCompare(b.name) },
};

const option = (value, label, selected) =>
  html`<option value="${value}" ${value === selected && html`selected`}>${label}</option>`;

export async function show(root, { params }) {
  const [everything, categories] = await Promise.all([api.products(), api.categories()]);
  const get = key => params.get(key) ?? '';
  // On a category's own page the category is fixed, so there is no menu to change it.
  const tab = categories.find(c => String(c.categoryId) === get('cat'));

  root.innerHTML = html`
    <div class="page">
      <h1 id="results-title"></h1>
      <div class="shop">
        <form class="filters" aria-label="Filter products"><details><summary>Filters</summary>
          <label class="field"><span>Search</span><input type="search" name="q" value="${get('q')}"></label>
          ${tab
            ? html`<input type="hidden" name="cat" value="${tab.categoryId}">`
            : html`<label class="field"><span>Category</span><select name="cat">
              ${option('', 'All categories', '')}
              ${categories.map(c => option(String(c.categoryId), c.name, ''))}</select></label>`}
          <label class="field"><span>Genre or type</span><select name="subCategory"></select></label>
          <div class="price-range">
            ${field('minPrice', 'Min price', get('minPrice'), html`type="number" min="0" step="0.01" placeholder="$0"`)}
            ${field('maxPrice', 'Max price', get('maxPrice'), html`type="number" min="0" step="0.01" placeholder="Any"`)}
          </div>
          <label class="check"><input type="checkbox" name="featured" value="1" ${get('featured') && html`checked`}> Featured only</label>
          <a class="btn btn-block" href="#/products${tab && `?cat=${tab.categoryId}`}" id="reset">Clear Filters</a></details>
        </form>
        <section aria-label="Results">
          <div class="results-bar">
            <p id="count" role="status"></p>
            <label>Sort by <select id="sort">${Object.entries(SORTS).map(([k, s]) => option(k, s.label, get('sort')))}</select></label>
          </div>
          <div id="results"></div>
        </section>
      </div>
    </div>`;

  const form = root.querySelector('.filters');
  const sort = root.querySelector('#sort');
  const results = root.querySelector('#results');
  let latest = 0;

  // Collapsed on small screens so products come first; always open on wide ones.
  const wide = window.matchMedia('(min-width: 861px)');
  const details = form.querySelector('details');
  details.open = wide.matches;
  wide.addEventListener('change', () => { if (wide.matches) details.open = true; });

  const fillGenres = selected => {
    const cat = form.elements.cat.value;
    const genres = [...new Set(everything
      .filter(p => !cat || String(p.categoryId) === cat)
      .map(p => p.subCategory).filter(Boolean))].sort();
    form.elements.subCategory.innerHTML =
      html`${option('', 'All', selected)}${genres.map(g => option(g, g, selected))}`;
  };

  async function update() {
    const request = ++latest;
    const filters = formValues(form);
    const category = categories.find(c => String(c.categoryId) === filters.cat);
    root.querySelector('#results-title').textContent = filters.q
      ? `Results for “${filters.q}”`
      : category?.name ?? (filters.featured ? 'Featured' : 'Shop All');

    let found;
    try {
      // Category, genre and price are filtered by the API; it has no text or featured filter.
      found = await api.products(filters);
    } catch (error) {
      if (request !== latest) return;
      root.querySelector('#count').textContent = '';
      results.innerHTML = emptyState("Products didn't load", error.message);
      return;
    }
    if (request !== latest) return;

    const words = filters.q.toLowerCase().split(/\s+/).filter(Boolean);
    const shown = found
      .filter(p => !filters.featured || p.featured)
      .filter(p => {
        const text = `${p.name} ${p.description ?? ''} ${p.subCategory ?? ''}`.toLowerCase();
        return words.every(w => text.includes(w));
      })
      .sort((SORTS[sort.value] ?? SORTS['']).compare);

    root.querySelector('#count').textContent = `${shown.length} ${shown.length === 1 ? 'product' : 'products'}`;
    results.innerHTML = shown.length
      ? html`<div class="grid">${shown.map(productCard)}</div>`
      : emptyState('No matches', 'Try a different search or clear the filters.');
  }

  function changed() {
    if (!form.reportValidity()) return;
    // Keep the address in step with the filters so a refresh or shared link matches.
    const qs = new URLSearchParams(Object.entries({ ...formValues(form), sort: sort.value }).filter(([, v]) => v));
    history.replaceState(null, '', `#/products${qs.size ? `?${qs}` : ''}`);
    update();
  }

  form.addEventListener('change', event => {
    if (event.target.name === 'cat') fillGenres(form.elements.subCategory.value);
    changed();
  });
  form.addEventListener('submit', event => { event.preventDefault(); changed(); });
  sort.addEventListener('change', changed);

  fillGenres(get('subCategory'));
  await update();
}
