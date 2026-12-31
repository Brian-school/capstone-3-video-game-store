import { api } from '../api.js';
import { busy, field, formValues, html, icon, imageSrc, money, toast } from '../ui.js';

const productForm = (p, categories) => html`
  ${field('name', 'Name', p.name, html`maxlength="100" required`)}
  <label class="field"><span>Description</span><textarea name="description" rows="3">${p.description}</textarea></label>
  <div class="form-grid">
    ${field('price', 'Price', p.price, html`type="number" min="0" max="99999999.99" step="0.01" required`)}
    ${field('stock', 'Stock', p.stock ?? 0, html`type="number" min="0" step="1" required`)}
    <label class="field"><span>Category</span><select name="categoryId" required>
      ${categories.map(c => html`<option value="${c.categoryId}" ${c.categoryId === p.categoryId && html`selected`}>${c.name}</option>`)}</select></label>
    ${field('subCategory', 'Genre or type', p.subCategory, html`maxlength="20"`)}
  </div>
  ${field('imageUrl', 'Image file name or URL', p.imageUrl, html`maxlength="200" placeholder="elden-ring.jpg"`)}
  <label class="check"><input type="checkbox" name="featured" ${p.featured && html`checked`}> Featured</label>`;

const categoryForm = c => html`
  ${field('name', 'Name', c.name, html`maxlength="100" required`)}
  <label class="field"><span>Description</span><textarea name="description" rows="3">${c.description}</textarea></label>`;

const rowActions = (id, name) => html`<td class="row-actions">
  <button class="link-button" type="button" data-edit="${id}" aria-label="Edit ${name}">Edit</button>
  <button class="link-button" type="button" data-delete="${id}" aria-label="Delete ${name}">Delete</button></td>`;

export async function show(root) {
  let products = [];
  let categories = [];
  let tab = 'products';
  let search = '';

  const load = async () => {
    [products, categories] = await Promise.all([api.products(), api.categories()]);
  };

  root.innerHTML = html`
    <div class="page">
      <h1>Manage Store</h1>
      <div class="section-head">
        <div class="tabs" role="group" aria-label="Section">
          <button type="button" data-tab="products" aria-pressed="true">Products</button>
          <button type="button" data-tab="categories" aria-pressed="false">Categories</button>
        </div>
        <button class="btn btn-primary" type="button" id="add"></button>
      </div>
      <label class="field admin-search"><span>Find by name</span><input type="search" id="find"></label>
      <div class="table-wrap" id="table"></div>
    </div>
    <dialog class="modal" aria-labelledby="edit-title"></dialog>`;
  const dialog = root.querySelector('dialog');

  function draw() {
    const matches = item => item.name.toLowerCase().includes(search.toLowerCase());
    const categoryName = id => categories.find(c => c.categoryId === id)?.name;
    root.querySelectorAll('[data-tab]').forEach(b => b.setAttribute('aria-pressed', b.dataset.tab === tab));
    root.querySelector('#add').textContent = tab === 'products' ? 'Add Product' : 'Add Category';
    root.querySelector('#table').innerHTML = tab === 'products'
      ? html`<table><thead><tr><th>Product</th><th>Category</th><th>Type</th><th class="num">Price</th><th class="num">Stock</th><th>Featured</th><th></th></tr></thead>
        <tbody>${products.filter(matches).map(p => html`<tr>
          <td><span class="cell-product"><img src="${imageSrc(p)}" alt="" loading="lazy">${p.name}</span></td>
          <td>${categoryName(p.categoryId)}</td><td>${p.subCategory}</td><td class="num">${money(p.price)}</td>
          <td class="num">${p.stock}</td><td>${p.featured ? 'Yes' : 'No'}</td>${rowActions(p.productId, p.name)}</tr>`)}</tbody></table>`
      : html`<table><thead><tr><th>Category</th><th>Description</th><th class="num">Products</th><th></th></tr></thead>
        <tbody>${categories.filter(matches).map(c => html`<tr><td>${c.name}</td><td>${c.description}</td>
          <td class="num">${products.filter(p => p.categoryId === c.categoryId).length}</td>${rowActions(c.categoryId, c.name)}</tr>`)}</tbody></table>`;
  }

  async function reload() {
    await load();
    draw();
    if (tab === 'categories') window.dispatchEvent(new CustomEvent('categories-changed'));
  }

  const find = id => (tab === 'products'
    ? products.find(p => p.productId === id)
    : categories.find(c => c.categoryId === id));

  function edit(id) {
    const isProduct = tab === 'products';
    const item = id ? find(id) : {};
    const noun = isProduct ? 'Product' : 'Category';
    dialog.innerHTML = html`
      <button class="modal-close" type="button" data-close aria-label="Close">${icon('close')}</button>
      <h2 id="edit-title">${id ? 'Edit' : 'Add'} ${noun}</h2>
      <form>${isProduct ? productForm(item, categories) : categoryForm(item)}
        <button class="btn btn-primary btn-block">Save ${noun}</button></form>`;
    dialog.querySelector('form').addEventListener('submit', event => {
      event.preventDefault();
      const form = event.currentTarget;
      busy(form, async () => {
        const values = formValues(form);
        if (isProduct) {
          const body = {
            ...values,
            price: Number(values.price),
            stock: Number(values.stock),
            categoryId: Number(values.categoryId),
            featured: form.elements.featured.checked,
          };
          await (id ? api.updateProduct(id, body) : api.createProduct(body));
        } else {
          await (id ? api.updateCategory(id, values) : api.createCategory(values));
        }
        dialog.close();
        toast(`${noun} saved.`);
        await reload();
      });
    });
    dialog.showModal();
  }

  async function remove(id) {
    const { name } = find(id);
    if (!window.confirm(`Delete “${name}”? This can't be undone.`)) return;
    try {
      await (tab === 'products' ? api.deleteProduct(id) : api.deleteCategory(id));
    } catch (error) {
      // The database refuses to delete rows that other rows still point to.
      if (error.status >= 500) {
        throw new Error(tab === 'products'
          ? `“${name}” couldn't be deleted. It may be in a customer's cart or a past order.`
          : `“${name}” couldn't be deleted. Move or delete its products first.`);
      }
      throw error;
    }
    toast(`${name} deleted.`);
    await reload();
  }

  root.addEventListener('click', event => {
    const button = event.target.closest('button');
    if (event.target === dialog || button?.matches('[data-close]')) dialog.close();
    if (!button) return;
    if (button.dataset.tab) { tab = button.dataset.tab; draw(); }
    if (button.id === 'add') edit();
    if (button.dataset.edit) edit(Number(button.dataset.edit));
    if (button.dataset.delete) busy(button, () => remove(Number(button.dataset.delete)));
  });
  root.querySelector('#find').addEventListener('input', event => { search = event.target.value; draw(); });

  await load();
  draw();
}
