
const API_BASE = "/api/v1";

const toastEl = document.getElementById("toast");
let categoriesCache = [];
let toastTimeout = null;

// ================= UTILITIES =================

function showToast(message, type = "success") {
  toastEl.textContent = message;
  toastEl.className = `toast ${type}`;

  clearTimeout(toastTimeout);

  toastTimeout = setTimeout(() => {
    toastEl.classList.add("hidden");
  }, 3500);
}

async function apiRequest(url, options = {}) {
  const res = await fetch(url, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...options.headers,
    },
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

function escapeHtml(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#039;");
}

// ================= TABS =================

document.querySelectorAll(".tab").forEach((btn) => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".tab").forEach((b) => {
      b.classList.remove("active");
    });

    btn.classList.add("active");

    const target = btn.dataset.tab;

    ["products", "categories", "customers", "inventory", "carts", "orders"]
      .forEach((tab) => {
        document
          .getElementById(`${tab}-section`)
          .classList.toggle("hidden", target !== tab);
      });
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
    categoriesCache = await apiRequest(
      `${API_BASE}/category/getAllCategory`
    );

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

  if (select) {
    const current = select.value;

    select.innerHTML =
      `<option value="">Select category...</option>` +
      categories
        .map(
          (c) =>
            `<option value="${c.id}">${escapeHtml(c.name)}</option>`
        )
        .join("");

    if (current) select.value = current;
  }

  const filterSelect = document.getElementById("product-category-filter");

  if (filterSelect) {
    const currentFilter = filterSelect.value;

    filterSelect.innerHTML =
      `<option value="">All Categories</option>` +
      categories
        .map(
          (c) =>
            `<option value="${c.id}">${escapeHtml(c.name)}</option>`
        )
        .join("");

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
      await apiRequest(
        `${API_BASE}/category/updateCategory/${id}`,
        {
          method: "PUT",
          body: JSON.stringify(payload),
        }
      );

      showToast("Category updated");
    } else {
      await apiRequest(
        `${API_BASE}/category/addCategory`,
        {
          method: "POST",
          body: JSON.stringify(payload),
        }
      );

      showToast("Category added");
    }

    resetCategoryForm();
    await loadCategories();
    await loadProducts();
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
    await apiRequest(
      `${API_BASE}/category/deleteCategory/${id}`,
      { method: "DELETE" }
    );

    showToast("Category deleted");

    await loadCategories();
    await loadProducts();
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

document
  .getElementById("refresh-categories")
  .addEventListener("click", loadCategories);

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
let productSearchTimeout = null;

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
      direction: sortDirSelect.value.toUpperCase(),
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
    populateInventoryProducts();
  } catch (err) {
    showToast(err.message, "error");
  }
}

function updatePaginationUI(page) {
  const total = page.totalPages || 1;

  pageInfoEl.textContent =
    `Page ${currentPage + 1} of ${total} (${page.totalElements ?? productsCache.length} items)`;

  prevPageBtn.disabled = page.first ?? (currentPage === 0);
  nextPageBtn.disabled = page.last ?? (currentPage + 1 >= total);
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

[categoryFilterSelect, sortBySelect, sortDirSelect, pageSizeSelect]
  .forEach((el) => {
    el.addEventListener("change", () => {
      currentPage = 0;
      loadProducts();
    });
  });

[searchNameInput, minPriceInput, maxPriceInput].forEach((el) => {
  el.addEventListener("input", () => {
    clearTimeout(productSearchTimeout);

    productSearchTimeout = setTimeout(() => {
      currentPage = 0;
      loadProducts();
    }, 400);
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
    category: {
      id: Number(productCategorySelect.value),
    },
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
  productCategorySelect.value = prod.category
    ? prod.category.id
    : "";
  productDescInput.value = prod.description || "";

  productSubmitBtn.textContent = "Update Product";
  productCancelBtn.classList.remove("hidden");
};

window.deleteProduct = async function (id) {
  if (!confirm("Delete this product?")) return;

  try {
    await apiRequest(
      `${API_BASE}/products/${id}`,
      { method: "DELETE" }
    );

    showToast("Product deleted");
    await loadProducts();
    await loadInventory();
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

document
  .getElementById("refresh-products")
  .addEventListener("click", loadProducts);

// ================= CUSTOMERS =================

const customerForm = document.getElementById("customer-form");
const customerIdInput = document.getElementById("customer-id");
const customerFirstInput = document.getElementById("customer-first-name");
const customerLastInput = document.getElementById("customer-last-name");
const customerEmailInput = document.getElementById("customer-email");
const customerPhoneInput = document.getElementById("customer-phone");
const customerAddressInput = document.getElementById("customer-address");
const customerSubmitBtn = document.getElementById("customer-submit-btn");
const customerCancelBtn = document.getElementById("customer-cancel-btn");

let customersCache = [];
let customersCurrentPage = 0;
let customersTotalPages = 1;
let customerSearchTimeout = null;

const customerSearchInput = document.getElementById("customer-search");
const customerPageSize = document.getElementById("customer-page-size");
const customerSortBy = document.getElementById("customer-sort-by");
const customerSortDir = document.getElementById("customer-sort-dir");

const customerPrevBtn = document.getElementById("prev-page-customers");
const customerNextBtn = document.getElementById("next-page-customers");
const customerPageInfo = document.getElementById("page-info-customers");

async function loadCustomers() {
  try {
    const params = new URLSearchParams({
      pageNumber: customersCurrentPage,
      pageSize: customerPageSize.value,
      sortBy: customerSortBy.value,
      direction: customerSortDir.value.toUpperCase(),
    });

    // Requires backend support for the "search" parameter.
    const search = customerSearchInput.value.trim();

    if (search) {
      params.set("search", search);
    }

    const page = await apiRequest(
      `${API_BASE}/customers?${params.toString()}`
    );

    customersCache = page.content || [];
    customersCurrentPage = page.number ?? 0;
    customersTotalPages = Math.max(page.totalPages || 1, 1);

    renderCustomers(customersCache);
    populateCustomerSelects(customersCache);
    updateCustomersPagination(page);
  } catch (err) {
    showToast(err.message, "error");
  }
}

function updateCustomersPagination(page) {
  const total = page.totalPages || 1;

  customerPageInfo.textContent =
    `Page ${customersCurrentPage + 1} of ${total} (${page.totalElements ?? 0} customers)`;

  customerPrevBtn.disabled = page.first ?? (customersCurrentPage === 0);
  customerNextBtn.disabled =
    page.last ?? (customersCurrentPage + 1 >= total);
}

customerPrevBtn.addEventListener("click", () => {
  if (customersCurrentPage > 0) {
    customersCurrentPage--;
    loadCustomers();
  }
});

customerNextBtn.addEventListener("click", () => {
  if (customersCurrentPage + 1 < customersTotalPages) {
    customersCurrentPage++;
    loadCustomers();
  }
});

[customerPageSize, customerSortBy, customerSortDir].forEach((el) => {
  el.addEventListener("change", () => {
    customersCurrentPage = 0;
    loadCustomers();
  });
});

customerSearchInput.addEventListener("input", () => {
  clearTimeout(customerSearchTimeout);

  customerSearchTimeout = setTimeout(() => {
    customersCurrentPage = 0;
    loadCustomers();
  }, 400);
});


function renderCustomers(customers) {
  const tbody = document.getElementById("customers-tbody");

  if (!customers || customers.length === 0) {
    tbody.innerHTML = `
      <tr>
        <td colspan="7">No customers found.</td>
      </tr>
    `;
    return;
  }

  tbody.innerHTML = customers.map((c) => `
    <tr>
      <td>${c.id}</td>
      <td>${escapeHtml(c.firstName || "-")}</td>
      <td>${escapeHtml(c.lastName || "-")}</td>
      <td>${escapeHtml(c.email || "-")}</td>
      <td>${escapeHtml(c.phone || "-")}</td>
      <td>${escapeHtml(c.address || "-")}</td>
      <td class="actions-cell">
        <button class="btn edit" onclick="editCustomer(${c.id})">
          Edit
        </button>
        <button class="btn danger" onclick="deleteCustomer(${c.id})">
          Delete
        </button>
      </td>
    </tr>
  `).join("");
}


function populateCustomerSelects(customers) {
  ["cart-customer", "order-customer"].forEach((selectId) => {
    const sel = document.getElementById(selectId);

    if (!sel) return;

    const cur = sel.value;

    sel.innerHTML =
      `<option value="">Select customer...</option>` +
      customers
        .map(
          (c) => `
          <option value="${c.id}">
            ${escapeHtml(c.firstName)} ${escapeHtml(c.lastName)}
            (${escapeHtml(c.email)})
          </option>`
        )
        .join("");

    if (cur) sel.value = cur;
  });
}

customerForm.addEventListener("submit", async (e) => {
  e.preventDefault();

  const id = customerIdInput.value;

  const payload = {
    firstName: customerFirstInput.value.trim(),
    lastName: customerLastInput.value.trim(),
    email: customerEmailInput.value.trim(),
    phone: customerPhoneInput.value.trim(),
    address: customerAddressInput.value.trim(),
  };

  try {
    if (id) {
      await apiRequest(`${API_BASE}/customers/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      });

      showToast("Customer updated");
    } else {
      await apiRequest(`${API_BASE}/customers`, {
        method: "POST",
        body: JSON.stringify(payload),
      });

      showToast("Customer added");
    }

    resetCustomerForm();
    await loadCustomers();
  } catch (err) {
    showToast(err.message, "error");
  }
});

window.editCustomer = function (id) {
  const c = customersCache.find((x) => x.id === id);

  if (!c) return;

  customerIdInput.value = c.id;
  customerFirstInput.value = c.firstName;
  customerLastInput.value = c.lastName;
  customerEmailInput.value = c.email;
  customerPhoneInput.value = c.phone || "";
  customerAddressInput.value = c.address || "";

  customerSubmitBtn.textContent = "Update Customer";
  customerCancelBtn.classList.remove("hidden");
};

window.deleteCustomer = async function (id) {
  if (!confirm("Delete this customer?")) return;

  try {
    await apiRequest(
      `${API_BASE}/customers/${id}`,
      { method: "DELETE" }
    );

    showToast("Customer deleted");
    await loadCustomers();
    await loadCarts();
    await loadOrders();
  } catch (err) {
    showToast(err.message, "error");
  }
};

function resetCustomerForm() {
  customerForm.reset();
  customerIdInput.value = "";
  customerSubmitBtn.textContent = "Add Customer";
  customerCancelBtn.classList.add("hidden");
}

customerCancelBtn.addEventListener("click", resetCustomerForm);

document
  .getElementById("refresh-customers")
  .addEventListener("click", loadCustomers);

// ================= INVENTORY =================

const inventoryForm = document.getElementById("inventory-form");
const inventoryProductSelect = document.getElementById("inventory-product");
const inventoryQtyInput = document.getElementById("inventory-quantity");

async function loadInventory() {
  try {
    const items = await apiRequest(`${API_BASE}/inventory`);

    renderInventory(items);
    populateInventoryProducts();
  } catch (err) {
    showToast(err.message, "error");
  }
}

function populateInventoryProducts() {
  [
    inventoryProductSelect,
    document.getElementById("cart-item-product"),
  ].forEach((sel) => {
    if (!sel) return;

    const cur = sel.value;

    sel.innerHTML =
      `<option value="">Select product...</option>` +
      productsCache
        .map(
          (p) => `
          <option value="${p.productId}">
            #${p.productId} - ${escapeHtml(p.name)}
          </option>`
        )
        .join("");

    if (cur) sel.value = cur;
  });
}

function renderInventory(items) {
  const tbody = document.getElementById("inventory-tbody");

  if (!items.length) {
    tbody.innerHTML = `<tr><td colspan="4">No inventory records found.</td></tr>`;
    return;
  }

  tbody.innerHTML = items
    .map(
      (i) => `
      <tr>
        <td>${i.id}</td>
        <td>${escapeHtml(i.product ? i.product.name : "-")}</td>
        <td>${i.quantity}</td>
        <td class="actions-cell">
          <button class="btn edit" onclick="updateInventoryQty(${i.id}, ${i.quantity})">Update Qty</button>
          <button class="btn danger" onclick="deleteInventory(${i.id})">Delete</button>
        </td>
      </tr>`
    )
    .join("");
}

inventoryForm.addEventListener("submit", async (e) => {
  e.preventDefault();

  try {
    await apiRequest(`${API_BASE}/inventory`, {
      method: "POST",
      body: JSON.stringify({
        product: {
          productId: Number(inventoryProductSelect.value),
        },
        quantity: Number(inventoryQtyInput.value || 0),
      }),
    });

    showToast("Inventory added");

    inventoryForm.reset();

    await loadInventory();
  } catch (err) {
    showToast(err.message, "error");
  }
});

window.updateInventoryQty = async function (id, currentQty) {
  const val = prompt("Enter new quantity:", currentQty);

  if (val === null) return;

  const quantity = Number(val);

  if (!Number.isInteger(quantity) || quantity < 0) {
    showToast("Quantity must be a non-negative integer", "error");
    return;
  }

  try {
    await apiRequest(
      `${API_BASE}/inventory/${id}?quantity=${encodeURIComponent(quantity)}`,
      { method: "PUT" }
    );

    showToast("Quantity updated");
    await loadInventory();
  } catch (err) {
    showToast(err.message, "error");
  }
};

window.deleteInventory = async function (id) {
  if (!confirm("Delete this inventory record?")) return;

  try {
    await apiRequest(
      `${API_BASE}/inventory/${id}`,
      { method: "DELETE" }
    );

    showToast("Inventory deleted");
    await loadInventory();
  } catch (err) {
    showToast(err.message, "error");
  }
};

document
  .getElementById("refresh-inventory")
  .addEventListener("click", loadInventory);

// ================= CARTS =================

const cartForm = document.getElementById("cart-form");
const cartCustomerSelect = document.getElementById("cart-customer");
const cartItemForm = document.getElementById("cart-item-form");
const cartItemCartSelect = document.getElementById("cart-item-cart");
const cartItemProductSelect = document.getElementById("cart-item-product");
const cartItemQtyInput = document.getElementById("cart-item-quantity");

async function loadCarts() {
  try {
    const carts = await apiRequest(`${API_BASE}/carts`);
    const tbody = document.getElementById("carts-tbody");

    if (cartItemCartSelect) {
      const cur = cartItemCartSelect.value;

      cartItemCartSelect.innerHTML =
        `<option value="">Select cart...</option>` +
        carts
          .map(
            (c) => `
            <option value="${c.id}">
              Cart #${c.id} (${
                c.customer
                  ? escapeHtml(`${c.customer.firstName} ${c.customer.lastName}`)
                  : "-"
              })
            </option>`
          )
          .join("");

      if (cur) cartItemCartSelect.value = cur;
    }

    if (!carts.length) {
      tbody.innerHTML = `<tr><td colspan="4">No carts found.</td></tr>`;
      return;
    }

    tbody.innerHTML = carts
      .map(
        (c) => `
        <tr>
          <td>${c.id}</td>
          <td>${
            c.customer
              ? escapeHtml(`${c.customer.firstName} ${c.customer.lastName}`)
              : "-"
          }</td>
          <td>${c.createdAt ? new Date(c.createdAt).toLocaleString() : "-"}</td>
          <td class="actions-cell">
            <button class="btn edit" onclick="viewCartItems(${c.id})">View Items</button>
            <button class="btn primary" onclick="checkoutCart(${c.id})">Checkout</button>
            <button class="btn danger" onclick="deleteCart(${c.id})">Delete</button>
          </td>
        </tr>`
      )
      .join("");
  } catch (err) {
    showToast(err.message, "error");
  }
}

cartForm.addEventListener("submit", async (e) => {
  e.preventDefault();

  try {
    await apiRequest(
      `${API_BASE}/carts/customer/${cartCustomerSelect.value}`,
      { method: "POST" }
    );

    showToast("Cart created");

    cartForm.reset();
    await loadCarts();
  } catch (err) {
    showToast(err.message, "error");
  }
});

cartItemForm.addEventListener("submit", async (e) => {
  e.preventDefault();

  const cartId = cartItemCartSelect.value;

  try {
    await apiRequest(`${API_BASE}/carts/${cartId}/items`, {
      method: "POST",
      body: JSON.stringify({
        productId: Number(cartItemProductSelect.value),
        quantity: Number(cartItemQtyInput.value),
      }),
    });

    showToast("Item added to cart");

    cartItemForm.reset();
    cartItemQtyInput.value = 1;

    await loadCarts();
    await viewCartItems(cartId);
  } catch (err) {
    showToast(err.message, "error");
  }
});

window.viewCartItems = async function (cartId) {
  try {
    const items = await apiRequest(
      `${API_BASE}/carts/${cartId}/items`
    );

    const card = document.getElementById("cart-items-card");
    const title = document.getElementById("cart-items-title");
    const tbody = document.getElementById("cart-items-tbody");

    title.textContent = `Cart #${cartId} Items`;
    card.classList.remove("hidden");

    if (!items.length) {
      tbody.innerHTML = `<tr><td colspan="5">No items in this cart.</td></tr>`;
      return;
    }

    tbody.innerHTML = items
      .map(
        (item) => `
        <tr>
          <td>${item.id}</td>
          <td>${
            item.product
              ? `#${item.product.productId} - ${escapeHtml(item.product.name)}`
              : "-"
          }</td>
          <td>$${item.product ? Number(item.product.price).toFixed(2) : "0.00"}</td>
          <td>${item.quantity}</td>
          <td class="actions-cell">
            <button class="btn edit" onclick="updateCartItemQty(${cartId}, ${item.id}, ${item.quantity})">Update Qty</button>
            <button class="btn danger" onclick="deleteCartItem(${cartId}, ${item.id})">Delete</button>
          </td>
        </tr>`
      )
      .join("");
  } catch (err) {
    showToast(err.message, "error");
  }
};

window.updateCartItemQty = async function (cartId, itemId, currentQty) {
  const val = prompt("Enter new quantity:", currentQty);

  if (val === null) return;

  const quantity = Number(val);

  if (!Number.isInteger(quantity) || quantity <= 0) {
    showToast("Quantity must be a positive integer", "error");
    return;
  }

  try {
    await apiRequest(
      `${API_BASE}/carts/${cartId}/items/${itemId}?quantity=${encodeURIComponent(quantity)}`,
      { method: "PUT" }
    );

    showToast("Cart item quantity updated");
    await viewCartItems(cartId);
  } catch (err) {
    showToast(err.message, "error");
  }
};

window.deleteCartItem = async function (cartId, itemId) {
  if (!confirm("Remove this item from cart?")) return;

  try {
    await apiRequest(
      `${API_BASE}/carts/${cartId}/items/${itemId}`,
      { method: "DELETE" }
    );

    showToast("Item removed from cart");
    await viewCartItems(cartId);
  } catch (err) {
    showToast(err.message, "error");
  }
};

window.checkoutCart = async function (cartId) {
  if (!confirm("Checkout this cart and deduct its items from inventory?")) return;

  try {
    await apiRequest(`${API_BASE}/carts/${cartId}/checkout`, {
      method: "POST",
    });

    showToast("Checkout completed");
    await loadCarts();
    await viewCartItems(cartId);
  } catch (err) {
    showToast(err.message, "error");
  }
};

window.deleteCart = async function (id) {
  if (!confirm("Delete this cart?")) return;

  try {
    await apiRequest(
      `${API_BASE}/carts/${id}`,
      { method: "DELETE" }
    );

    showToast("Cart deleted");
    await loadCarts();
  } catch (err) {
    showToast(err.message, "error");
  }
};

document
  .getElementById("refresh-carts")
  .addEventListener("click", loadCarts);

// ================= ORDERS =================

const orderForm = document.getElementById("order-form");
const orderCustomerSelect = document.getElementById("order-customer");
const ordersTbody = document.getElementById("orders-tbody");

ordersTbody.addEventListener("click", (event) => {
  if (!(event.target instanceof Element)) return;

  const statusButton = event.target.closest("[data-order-status-id]");
  const itemsButton = event.target.closest("[data-order-items-id]");

  if (itemsButton) {
    window.viewOrderItems(itemsButton.dataset.orderItemsId);
    return;
  }

  if (!statusButton) return;

  window.updateOrderStatus(
    statusButton.dataset.orderStatusId,
    statusButton.dataset.currentStatus
  );
});

async function loadOrders() {
  try {
    const orders = await apiRequest(`${API_BASE}/orders`);

    if (!orders.length) {
      ordersTbody.innerHTML = `<tr><td colspan="5">No orders found.</td></tr>`;
      return;
    }

    ordersTbody.innerHTML = orders
      .map(
        (o) => `
        <tr>
          <td>${o.id}</td>
          <td>${
            o.customer
              ? escapeHtml(`${o.customer.firstName} ${o.customer.lastName}`)
              : "-"
          }</td>
          <td>${escapeHtml(o.status)}</td>
          <td>$${Number(o.totalAmount || 0).toFixed(2)}</td>
          <td class="actions-cell">
            <button
              class="btn secondary"
              data-order-items-id="${o.id}"
            >View Items</button>
            <button
              class="btn edit"
              data-order-status-id="${o.id}"
              data-current-status="${escapeHtml(o.status)}"
            >Status</button>
            <button class="btn danger" onclick="deleteOrder(${o.id})">Delete</button>
          </td>
        </tr>`
      )
      .join("");
  } catch (err) {
    showToast(err.message, "error");
  }
}

orderForm.addEventListener("submit", async (e) => {
  e.preventDefault();

  try {
    await apiRequest(
      `${API_BASE}/orders/customer/${orderCustomerSelect.value}`,
      { method: "POST" }
    );

    showToast("Order created");

    orderForm.reset();
    await loadOrders();
  } catch (err) {
    showToast(err.message, "error");
  }
});

window.viewOrderItems = async function (orderId) {
  try {
    const items = await apiRequest(`${API_BASE}/orders/${orderId}/items`);
    const card = document.getElementById("order-items-card");
    const title = document.getElementById("order-items-title");
    const tbody = document.getElementById("order-items-tbody");

    title.textContent = `Order #${orderId} Items`;
    card.classList.remove("hidden");

    if (!items.length) {
      tbody.innerHTML = `<tr><td colspan="5">No items in this order.</td></tr>`;
      return;
    }

    tbody.innerHTML = items
      .map((item) => {
        const unitPrice = Number(item.unitPrice || 0);
        const quantity = Number(item.quantity || 0);

        return `
          <tr>
            <td>${item.id}</td>
            <td>${
              item.product
                ? `#${item.product.productId} - ${escapeHtml(item.product.name)}`
                : "-"
            }</td>
            <td>$${unitPrice.toFixed(2)}</td>
            <td>${quantity}</td>
            <td>$${(unitPrice * quantity).toFixed(2)}</td>
          </tr>`;
      })
      .join("");
  } catch (err) {
    showToast(err.message, "error");
  }
};

window.updateOrderStatus = async function (id, currentStatus) {
  const status = prompt(
    "Enter new status (e.g. PENDING, SHIPPED, DELIVERED):",
    currentStatus
  );

  if (!status || !status.trim()) return;

  try {
    await apiRequest(
      `${API_BASE}/orders/${id}/status?status=${encodeURIComponent(status.trim())}`,
      { method: "PUT" }
    );

    showToast("Order status updated");
    await loadOrders();
  } catch (err) {
    showToast(err.message, "error");
  }
};

window.deleteOrder = async function (id) {
  if (!confirm("Delete this order?")) return;

  try {
    await apiRequest(
      `${API_BASE}/orders/${id}`,
      { method: "DELETE" }
    );

    showToast("Order deleted");
    await loadOrders();
  } catch (err) {
    showToast(err.message, "error");
  }
};

document
  .getElementById("refresh-orders")
  .addEventListener("click", loadOrders);

// ================= INITIALIZATION =================

async function initializeApp() {
  await loadCategories();
  await loadProducts();
  await loadCustomers();

  await Promise.all([
    loadInventory(),
    loadCarts(),
    loadOrders(),
  ]);
}

initializeApp();
