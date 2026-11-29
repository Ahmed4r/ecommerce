const API_BASE = "/api/v1";

const toastEl = document.getElementById("toast");
let categoriesCache = [];

function showToast(message, type = "success") {
  toastEl.textContent = message;
  toastEl.className = `toast ${type}`;
  setTimeout(() => toastEl.classList.add("hidden"), 3500);
}

async function apiRequest(url, options = {}) {
  const res = await fetch(url, {
    headers: { "Content-Type": "application/json" },
    ...options,
  });
  if (!res.ok) {
    let errMsg = `Request failed (${res.status})`;
    try {
      const data = await res.json();
      errMsg = data.message || data.error || errMsg;
    } catch (_) {}
    throw new Error(errMsg);
  }
  if (res.status === 204) return null;
  return res.json();
}

// Tabs
document.querySelectorAll(".tab").forEach((btn) => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".tab").forEach((b) => b.classList.remove("active"));
    btn.classList.add("active");
    const target = btn.dataset.tab;
    document.getElementById("products-section").classList.toggle("hidden", target !== "products");
    document.getElementById("categories-section").classList.toggle("hidden", target !== "categories");
  });
});

// ================= CATEGORIES =================
const categoryForm = document.getElementById("category-form");
const categoryIdInput = document.getElementById("category-id");
const categoryNameInput = document.getElementById("category-name");
const categoryDescInput = document.getElementById("category-description");
const categorySubmitBtn = document.getElementById("category-submit-btn");
const categoryCancelBtn = document.getElementById("category-cancel-btn");

async function loadCategories() {
  try {
    categoriesCache = await apiRequest(`${API_BASE}/category/getAllCategory`);
    renderCategories(categoriesCache);
    populateCategorySelect(categoriesCache);
  } catch (err) {
    showToast(err.message, "error");
  }
}

function renderCategories(categories) {
  const tbody = document.getElementById("categories-tbody");
  if (!categories.length) {
    tbody.innerHTML = `<tr><td colspan="4">No categories found.</td></tr>`;
    return;
  }
  tbody.innerHTML = categories
    .map(
      (c) => `
      <tr>
        <td>${c.id}</td>
        <td>${escapeHtml(c.name)}</td>
        <td>${escapeHtml(c.description || "-")}</td>
        <td class="actions-cell">
          <button class="btn edit" onclick="editCategory(${c.id})">Edit</button>
          <button class="btn danger" onclick="deleteCategory(${c.id})">Delete</button>
        </td>
      </tr>`
    )
    .join("");
}

function populateCategorySelect(categories) {
  const select = document.getElementById("product-category");
  const current = select.value;
  select.innerHTML =
    `<option value="">Select category...</option>` +
    categories.map((c) => `<option value="${c.id}">${escapeHtml(c.name)}</option>`).join("");
  if (current) select.value = current;

  const filterSelect = document.getElementById("product-category-filter");
  if (filterSelect) {
    const currentFilter = filterSelect.value;
    filterSelect.innerHTML =
      `<option value="">All Categories</option>` +
      categories.map((c) => `<option value="${c.id}">${escapeHtml(c.name)}</option>`).join("");
    if (currentFilter) filterSelect.value = currentFilter;
  }
}

categoryForm.addEventListener("submit", async (e) => {
  e.preventDefault();
  const id = categoryIdInput.value;
  const payload = {
    name: categoryNameInput.value.trim(),
    description: categoryDescInput.value.trim(),
  };

  try {
    if (id) {
      await apiRequest(`${API_BASE}/category/updateCategory/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      });
      showToast("Category updated");
    } else {
      await apiRequest(`${API_BASE}/category/addCategory`, {
        method: "POST",
        body: JSON.stringify(payload),
      });
      showToast("Category added");
    }
    resetCategoryForm();
    await loadCategories();
  } catch (err) {
    showToast(err.message, "error");
  }
});

window.editCategory = function (id) {
  const cat = categoriesCache.find((c) => c.id === id);
  if (!cat) return;
  categoryIdInput.value = cat.id;
  categoryNameInput.value = cat.name;
  categoryDescInput.value = cat.description || "";
  categorySubmitBtn.textContent = "Update Category";
  categoryCancelBtn.classList.remove("hidden");
};

window.deleteCategory = async function (id) {
  if (!confirm("Delete this category?")) return;
  try {
    await apiRequest(`${API_BASE}/category/deleteCategory/${id}`, { method: "DELETE" });
    showToast("Category deleted");
    await loadCategories();
  } catch (err) {
    showToast(err.message, "error");
  }
};

function resetCategoryForm() {
  categoryForm.reset();
  categoryIdInput.value = "";
  categorySubmitBtn.textContent = "Add Category";
  categoryCancelBtn.classList.add("hidden");
}

categoryCancelBtn.addEventListener("click", resetCategoryForm);
document.getElementById("refresh-categories").addEventListener("click", loadCategories);

// ================= PRODUCTS =================
const productForm = document.getElementById("product-form");
const productIdInput = document.getElementById("product-id");
const productNameInput = document.getElementById("product-name");
const productPriceInput = document.getElementById("product-price");
const productStockInput = document.getElementById("product-stock");
const productCategorySelect = document.getElementById("product-category");
const productDescInput = document.getElementById("product-description");
const productSubmitBtn = document.getElementById("product-submit-btn");
const productCancelBtn = document.getElementById("product-cancel-btn");

let productsCache = [];
let currentPage = 0;
let totalPages = 1;

const searchNameInput = document.getElementById("product-search-name");
const minPriceInput = document.getElementById("product-min-price");
const maxPriceInput = document.getElementById("product-max-price");
const categoryFilterSelect = document.getElementById("product-category-filter");
const sortBySelect = document.getElementById("product-sort-by");
const sortDirSelect = document.getElementById("product-sort-dir");
const pageSizeSelect = document.getElementById("product-page-size");
const prevPageBtn = document.getElementById("prev-page-btn");
const nextPageBtn = document.getElementById("next-page-btn");
const pageInfoEl = document.getElementById("page-info");

async function loadProducts() {
  try {
    const params = new URLSearchParams({
      pageNumber: currentPage,
      pageSize: pageSizeSelect.value,
      sortBy: sortBySelect.value,
      direction: sortDirSelect.value,
    });
    const name = searchNameInput.value.trim();
    const minPrice = minPriceInput.value;
    const maxPrice = maxPriceInput.value;
    const categoryId = categoryFilterSelect.value;

    const hasFilters = name || minPrice || maxPrice || categoryId;
    if (name) params.set("name", name);
    if (minPrice) params.set("minPrice", minPrice);
    if (maxPrice) params.set("maxPrice", maxPrice);
    if (categoryId) params.set("categoryId", categoryId);

    const url = hasFilters
      ? `${API_BASE}/products/search?${params.toString()}`
      : `${API_BASE}/products?${params.toString()}`;
    const page = await apiRequest(url);
    productsCache = page.content || [];
    totalPages = Math.max(page.totalPages || 1, 1);
    currentPage = page.number ?? 0;
    renderProducts(productsCache);
    updatePaginationUI(page);
  } catch (err) {
    showToast(err.message, "error");
  }
}

function updatePaginationUI(page) {
  const total = page.totalPages || 1;
  pageInfoEl.textContent = `Page ${currentPage + 1} of ${total} (${page.totalElements ?? productsCache.length} items)`;
  prevPageBtn.disabled = page.first ?? currentPage === 0;
  nextPageBtn.disabled = page.last ?? currentPage + 1 >= total;
}

prevPageBtn.addEventListener("click", () => {
  if (currentPage > 0) {
    currentPage--;
    loadProducts();
  }
});

nextPageBtn.addEventListener("click", () => {
  if (currentPage + 1 < totalPages) {
    currentPage++;
    loadProducts();
  }
});

[categoryFilterSelect, sortBySelect, sortDirSelect, pageSizeSelect].forEach((el) => {
  el.addEventListener("change", () => {
    currentPage = 0;
    loadProducts();
  });
});

[searchNameInput, minPriceInput, maxPriceInput].forEach((el) => {
  el.addEventListener("input", () => {
    currentPage = 0;
    loadProducts();
  });
});

function renderProducts(products) {
  const tbody = document.getElementById("products-tbody");
  if (!products.length) {
    tbody.innerHTML = `<tr><td colspan="7">No products found.</td></tr>`;
    return;
  }
  tbody.innerHTML = products
    .map(
      (p) => `
      <tr>
        <td>${p.productId}</td>
        <td>${escapeHtml(p.name)}</td>
        <td>${escapeHtml(p.category ? p.category.name : "-")}</td>
        <td>$${Number(p.price).toFixed(2)}</td>
        <td>${p.stock ?? 0}</td>
        <td>${escapeHtml(p.description || "-")}</td>
        <td class="actions-cell">
          <button class="btn edit" onclick="editProduct(${p.productId})">Edit</button>
          <button class="btn danger" onclick="deleteProduct(${p.productId})">Delete</button>
        </td>
      </tr>`
    )
    .join("");
}

productForm.addEventListener("submit", async (e) => {
  e.preventDefault();
  const id = productIdInput.value;
  const payload = {
    name: productNameInput.value.trim(),
    description: productDescInput.value.trim(),
    price: Number(productPriceInput.value),
    stock: Number(productStockInput.value || 0),
    category: { id: Number(productCategorySelect.value) },
  };

  try {
    if (id) {
      await apiRequest(`${API_BASE}/products/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      });
      showToast("Product updated");
    } else {
      await apiRequest(`${API_BASE}/products`, {
        method: "POST",
        body: JSON.stringify(payload),
      });
      showToast("Product added");
    }
    resetProductForm();
    await loadProducts();
  } catch (err) {
    showToast(err.message, "error");
  }
});

window.editProduct = function (id) {
  const prod = productsCache.find((p) => p.productId === id);
  if (!prod) return;
  productIdInput.value = prod.productId;
  productNameInput.value = prod.name;
  productPriceInput.value = prod.price;
  productStockInput.value = prod.stock ?? 0;
  productCategorySelect.value = prod.category ? prod.category.id : "";
  productDescInput.value = prod.description || "";
  productSubmitBtn.textContent = "Update Product";
  productCancelBtn.classList.remove("hidden");
};

window.deleteProduct = async function (id) {
  if (!confirm("Delete this product?")) return;
  try {
    await apiRequest(`${API_BASE}/products/${id}`, { method: "DELETE" });
    showToast("Product deleted");
    await loadProducts();
  } catch (err) {
    showToast(err.message, "error");
  }
};

function resetProductForm() {
  productForm.reset();
  productIdInput.value = "";
  productStockInput.value = 0;
  productSubmitBtn.textContent = "Add Product";
  productCancelBtn.classList.add("hidden");
}

productCancelBtn.addEventListener("click", resetProductForm);
document.getElementById("refresh-products").addEventListener("click", loadProducts);

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

// Initial load
loadCategories().then(loadProducts);
