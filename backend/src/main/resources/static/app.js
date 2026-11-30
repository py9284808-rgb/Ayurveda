// ============================================================================
// AyurvedaCare AngularJS Application
// Implements Single-Merchant Cart Guard, Storefronts, AI Copilots & Admin Portals
// ============================================================================

const app = angular.module('ayurvedaApp', []);

app.controller('MainController', ['$scope', '$http', function($scope, $http) {
    // Current Active Tab: 'storefront', 'cart', 'my-orders', 'merchant', 'admin'
    $scope.currentView = 'storefront';
    $scope.activeSlug = 'kerala-ayurveda';
    $scope.stores = [];
    $scope.activeStore = null;
    $scope.products = [];
    $scope.filters = { query: '', category: '', dosha: '', form: '' };
    $scope.selectedProduct = null;

    // Authentication State
    $scope.currentUser = null;
    $scope.authToken = localStorage.getItem('ayur_jwt');
    $scope.authForm = { email: '', password: '', name: '', role: 'CUSTOMER', isRegister: false, businessName: '', businessSlug: '' };
    $scope.showAuthModal = false;

    // Cart & Single-Merchant Guard (FR-16)
    $scope.cart = JSON.parse(localStorage.getItem('ayur_cart') || '{"businessId": null, "businessSlug": null, "businessName": null, "items": []}');
    $scope.checkoutForm = { shippingName: '', shippingAddress: '', shippingPhone: '' };
    $scope.orderSuccess = null;

    // Customer AI Chat Widget (FR-27 to FR-29)
    $scope.chatOpen = false;
    $scope.chatMessages = [
        { sender: 'bot', text: 'Namaste! I am your AyurvedaCare store assistant. Ask me about our shipping, returns, or botanical product formulations.' }
    ];
    $scope.chatInput = '';
    $scope.chatLoading = false;

    // Merchant Portal Data
    $scope.merchantMetrics = null;
    $scope.merchantProducts = [];
    $scope.merchantOrders = [];
    $scope.merchantOrderFilter = { status: '', keyword: '' };
    $scope.productForm = { name: '', category: 'General Wellness', price: 299, stockQuantity: 20, sku: '', classicalForm: 'Churna', doshaSuitability: 'Tridoshic', botanicalIngredients: '', description: '', published: true };
    $scope.editingProductId = null;
    $scope.showProductModal = false;

    // Merchant AI Description Copilot (FR-24 to FR-26)
    $scope.aiPrompt = { productName: '', botanicalIngredients: '', keyBenefits: '' };
    $scope.aiResult = null;
    $scope.aiLoading = false;
    $scope.showAiModal = false;

    // Admin Console Data
    $scope.adminTelemetry = null;
    $scope.adminTenants = [];
    $scope.adminModerationQueue = [];
    $scope.adminLogs = [];

    // Notifications
    $scope.toast = null;
    function showToast(msg, type = 'info') {
        $scope.toast = { msg, type };
        setTimeout(() => { $scope.toast = null; $scope.$apply(); }, 4000);
    }

    // HTTP Helper with Authorization Header
    function authHeaders() {
        return $scope.authToken ? { headers: { 'Authorization': 'Bearer ' + $scope.authToken } } : {};
    }

    // ------------------------------------------------------------------------
    // 1. Initial Load & Session Initialization
    // ------------------------------------------------------------------------
    $scope.init = function() {
        $scope.loadStores();
        if ($scope.authToken) {
            $scope.fetchCurrentUser();
        }
    };

    $scope.fetchCurrentUser = function() {
        $http.get('/api/auth/me', authHeaders()).then(res => {
            $scope.currentUser = res.data;
            if ($scope.currentUser.role === 'BUSINESS_OWNER' && $scope.currentUser.businessId) {
                $scope.loadMerchantData();
            } else if ($scope.currentUser.role === 'PLATFORM_ADMIN') {
                $scope.loadAdminData();
            }
        }).catch(() => {
            $scope.logout();
        });
    };

    $scope.loadStores = function() {
        $http.get('/api/storefront/list').then(res => {
            $scope.stores = res.data;
            if ($scope.stores.length > 0) {
                const found = $scope.stores.find(s => s.slug === $scope.activeSlug);
                $scope.selectStore(found || $scope.stores[0]);
            }
        });
    };

    $scope.getProductImage = function(p) {
        if (!p) return '/images/triphala.svg';
        if (p.imagesJson) {
            try {
                let img = p.imagesJson.trim();
                if (img.startsWith('[')) {
                    const arr = JSON.parse(img);
                    if (Array.isArray(arr) && arr.length > 0 && arr[0]) {
                        img = arr[0];
                    }
                }
                if (img.startsWith('/') || img.startsWith('http') || img.startsWith('data:')) {
                    return img;
                }
            } catch (e) {}
        }
        const name = (p.name || '').toLowerCase();
        const form = (p.classicalForm || '').toLowerCase();
        if (name.includes('triphala') || form.includes('churna')) return '/images/triphala.svg';
        if (name.includes('ashwagandha') || form.includes('vati')) return '/images/ashwagandha.svg';
        if (name.includes('shilajit')) return '/images/shilajit.svg';
        if (name.includes('kumkumadi')) return '/images/kumkumadi.svg';
        if (name.includes('kshirabala') || form.includes('taila')) return '/images/taila.svg';
        if (name.includes('drakshasava') || form.includes('asava')) return '/images/asava.svg';
        return '/images/triphala.svg';
    };

    $scope.selectStore = function(store) {
        $scope.activeStore = store;
        $scope.activeSlug = store.slug;
        $scope.currentView = 'storefront';
        $scope.loadStoreProducts();
    };

    $scope.loadStoreProducts = function() {
        if (!$scope.activeSlug) return;
        let url = '/api/storefront/' + $scope.activeSlug + '/products?';
        if ($scope.filters.query) url += 'query=' + encodeURIComponent($scope.filters.query) + '&';
        if ($scope.filters.category) url += 'category=' + encodeURIComponent($scope.filters.category) + '&';
        if ($scope.filters.dosha) url += 'dosha=' + encodeURIComponent($scope.filters.dosha) + '&';
        if ($scope.filters.form) url += 'form=' + encodeURIComponent($scope.filters.form);

        $http.get(url).then(res => {
            $scope.products = res.data;
        });
    };

    // ------------------------------------------------------------------------
    // 2. Authentication Flow (FR-01 to FR-05)
    // ------------------------------------------------------------------------
    $scope.submitAuth = function() {
        const endpoint = $scope.authForm.isRegister ? '/api/auth/register' : '/api/auth/login';
        $http.post(endpoint, $scope.authForm).then(res => {
            $scope.authToken = res.data.token;
            localStorage.setItem('ayur_jwt', $scope.authToken);
            $scope.showAuthModal = false;
            $scope.fetchCurrentUser();
            showToast('Authentication successful! Welcome ' + res.data.name, 'success');
        }).catch(err => {
            showToast(err.data && err.data.message ? err.data.message : 'Authentication failed', 'error');
        });
    };

    $scope.logout = function() {
        $scope.currentUser = null;
        $scope.authToken = null;
        localStorage.removeItem('ayur_jwt');
        $scope.currentView = 'storefront';
        showToast('Logged out securely', 'info');
    };

    // ------------------------------------------------------------------------
    // 3. Cart & Single-Merchant Guard (FR-15, FR-16, FR-17)
    // ------------------------------------------------------------------------
    $scope.addToCart = function(product) {
        // Enforce Single-Merchant Cart Guard (FR-16)
        if ($scope.cart.businessId && $scope.cart.businessId !== product.businessId && $scope.cart.items.length > 0) {
            const confirmReset = confirm(
                "Single-Merchant Restriction (FR-16):\nYour cart contains formulations from '" +
                ($scope.cart.businessName || 'another merchant') + "'.\n\n" +
                "AyurvedaCare mandates individual tenant checkouts. Would you like to clear your cart and start fresh with '" +
                $scope.activeStore.name + "'?"
            );
            if (confirmReset) {
                $scope.clearCart();
            } else {
                return;
            }
        }

        $scope.cart.businessId = product.businessId;
        $scope.cart.businessSlug = $scope.activeSlug;
        $scope.cart.businessName = $scope.activeStore ? $scope.activeStore.name : 'Store #' + product.businessId;

        const existing = $scope.cart.items.find(i => i.product.id === product.id);
        if (existing) {
            if (existing.quantity >= product.stockQuantity) {
                showToast('Cannot add more: Available stock limit reached', 'error');
                return;
            }
            existing.quantity++;
        } else {
            $scope.cart.items.push({ product: product, quantity: 1 });
        }

        $scope.saveCart();
        showToast('Added ' + product.name + ' to cart', 'success');
    };

    $scope.updateCartQty = function(item, delta) {
        item.quantity += delta;
        if (item.quantity <= 0) {
            $scope.cart.items = $scope.cart.items.filter(i => i.product.id !== item.product.id);
        }
        if ($scope.cart.items.length === 0) {
            $scope.clearCart();
        } else {
            $scope.saveCart();
        }
    };

    $scope.clearCart = function() {
        $scope.cart = { businessId: null, businessSlug: null, businessName: null, items: [] };
        $scope.saveCart();
    };

    $scope.saveCart = function() {
        localStorage.setItem('ayur_cart', JSON.stringify($scope.cart));
    };

    $scope.getCartTotal = function() {
        let total = 0;
        if ($scope.cart && $scope.cart.items) {
            $scope.cart.items.forEach(i => { total += (i.product.price * i.quantity); });
        }
        return total;
    };

    $scope.getCartCount = function() {
        let count = 0;
        if ($scope.cart && $scope.cart.items) {
            $scope.cart.items.forEach(i => { count += i.quantity; });
        }
        return count;
    };

    // ------------------------------------------------------------------------
    // 4. Atomic Concurrency Checkout (FR-17, FR-18, FR-19, FR-20)
    // ------------------------------------------------------------------------
    $scope.submitCheckout = function() {
        if (!$scope.currentUser) {
            $scope.showAuthModal = true;
            showToast('Please log in or register to complete your order', 'info');
            return;
        }

        const payload = {
            businessId: $scope.cart.businessId,
            shippingName: $scope.checkoutForm.shippingName || $scope.currentUser.name,
            shippingAddress: $scope.checkoutForm.shippingAddress || $scope.currentUser.shippingAddress,
            shippingPhone: $scope.checkoutForm.shippingPhone || $scope.currentUser.phone || '+91-9876543210',
            items: $scope.cart.items.map(i => ({ productId: i.product.id, quantity: i.quantity }))
        };

        $http.post('/api/orders/checkout', payload, authHeaders()).then(res => {
            $scope.orderSuccess = res.data;
            $scope.clearCart();
            showToast('Order confirmed! Tracking Number: ' + res.data.orderNumber, 'success');
        }).catch(err => {
            if (err.status === 409) {
                // Section 3.4 Concurrency Conflict
                alert('CONCURRENCY LOCK NOTICE (HTTP 409 Conflict):\n' +
                      err.data.message + '\nInventory was updated atomically.');
            } else {
                showToast(err.data && err.data.message ? err.data.message : 'Checkout failed', 'error');
            }
        });
    };

    // ------------------------------------------------------------------------
    // 5. Customer AI Chat Support (FR-27 to FR-29)
    // ------------------------------------------------------------------------
    $scope.sendChatMessage = function() {
        if (!$scope.chatInput.trim()) return;

        const userMsg = $scope.chatInput.trim();
        $scope.chatMessages.push({ sender: 'user', text: userMsg });
        $scope.chatInput = '';
        $scope.chatLoading = true;

        $http.post('/api/ai/storefront-chat', {
            businessSlug: $scope.activeSlug,
            message: userMsg
        }).then(res => {
            $scope.chatLoading = false;
            $scope.chatMessages.push({
                sender: 'bot',
                text: res.data.reply,
                isRefusal: res.data.refusedDueToMedicalInquiry
            });
        }).catch(err => {
            $scope.chatLoading = false;
            $scope.chatMessages.push({
                sender: 'bot',
                text: 'Service temporarily busy. Please contact the store administrator directly.'
            });
        });
    };

    // ------------------------------------------------------------------------
    // 6. Merchant Management Portal (FR-32 to FR-35, FR-24 to FR-26)
    // ------------------------------------------------------------------------
    $scope.loadMerchantData = function() {
        $http.get('/api/merchant/analytics/metrics', authHeaders()).then(res => {
            $scope.merchantMetrics = res.data;
        });
        $http.get('/api/merchant/products', authHeaders()).then(res => {
            $scope.merchantProducts = res.data;
        });
        $scope.filterMerchantOrders();
    };

    $scope.filterMerchantOrders = function() {
        let url = '/api/merchant/orders?';
        if ($scope.merchantOrderFilter.status) url += 'status=' + $scope.merchantOrderFilter.status + '&';
        if ($scope.merchantOrderFilter.keyword) url += 'keyword=' + encodeURIComponent($scope.merchantOrderFilter.keyword);
        $http.get(url, authHeaders()).then(res => {
            $scope.merchantOrders = res.data;
        });
    };

    $scope.updateOrderStatus = function(order, nextStatus) {
        $http.put('/api/merchant/orders/' + order.orderNumber + '/status', { status: nextStatus }, authHeaders()).then(res => {
            order.orderStatus = res.data.orderStatus;
            showToast('Order ' + order.orderNumber + ' marked as ' + nextStatus, 'success');
            $scope.loadMerchantData();
        }).catch(err => {
            showToast(err.data && err.data.message ? err.data.message : 'Status update failed', 'error');
        });
    };

    $scope.openProductModal = function(product) {
        if (product) {
            $scope.editingProductId = product.id;
            $scope.productForm = angular.copy(product);
        } else {
            $scope.editingProductId = null;
            $scope.productForm = {
                name: '', category: 'General Wellness', price: 299, stockQuantity: 20,
                sku: 'AYUR-' + Math.floor(Math.random() * 9000 + 1000),
                classicalForm: 'Churna', doshaSuitability: 'Tridoshic',
                botanicalIngredients: '', description: '', published: true
            };
        }
        $scope.showProductModal = true;
    };

    $scope.saveProduct = function() {
        if ($scope.editingProductId) {
            $http.put('/api/merchant/products/' + $scope.editingProductId, $scope.productForm, authHeaders()).then(() => {
                showToast('Product updated successfully', 'success');
                $scope.showProductModal = false;
                $scope.loadMerchantData();
            });
        } else {
            $http.post('/api/merchant/products', $scope.productForm, authHeaders()).then(() => {
                showToast('New formulation published to catalog', 'success');
                $scope.showProductModal = false;
                $scope.loadMerchantData();
            });
        }
    };

    $scope.deleteProduct = function(productId) {
        if (!confirm('Are you sure you want to archive this product? It will be soft-deleted.')) return;
        $http.delete('/api/merchant/products/' + productId, authHeaders()).then(() => {
            showToast('Product archived safely', 'info');
            $scope.loadMerchantData();
        });
    };

    // AI Description Copilot with Human Review (FR-24, FR-25, FR-26)
    $scope.generateAIDescription = function() {
        $scope.aiLoading = true;
        $http.post('/api/ai/generate-description', $scope.aiPrompt, authHeaders()).then(res => {
            $scope.aiLoading = false;
            $scope.aiResult = res.data;
        }).catch(err => {
            $scope.aiLoading = false;
            showToast(err.data && err.data.message ? err.data.message : 'AI generation error', 'error');
        });
    };

    $scope.applyAIDescription = function() {
        if ($scope.aiResult) {
            $scope.productForm.description = $scope.aiResult.generatedDescription;
            $scope.showAiModal = false;
            showToast('AI draft applied to product form. Review before saving.', 'success');
        }
    };

    // ------------------------------------------------------------------------
    // 7. Platform Administration Console (FR-36 to FR-41)
    // ------------------------------------------------------------------------
    $scope.loadAdminData = function() {
        $http.get('/api/admin/telemetry', authHeaders()).then(res => {
            $scope.adminTelemetry = res.data;
        });
        $http.get('/api/admin/tenants', authHeaders()).then(res => {
            $scope.adminTenants = res.data;
        });
        $http.get('/api/admin/moderation/queue', authHeaders()).then(res => {
            $scope.adminModerationQueue = res.data;
        });
        $http.get('/api/admin/audit-logs', authHeaders()).then(res => {
            $scope.adminLogs = res.data;
        });
    };

    $scope.toggleTenantStatus = function(tenant) {
        const next = tenant.storeStatus === 'PUBLISHED' ? 'SUSPENDED' : 'PUBLISHED';
        $http.put('/api/admin/tenants/' + tenant.id + '/status', { status: next }, authHeaders()).then(res => {
            tenant.storeStatus = res.data.storeStatus;
            showToast('Tenant status updated to ' + next, 'success');
            $scope.loadAdminData();
        });
    };

    // Customer purchase history
    $scope.customerOrders = [];
    $scope.loadCustomerOrders = function() {
        $http.get('/api/orders/my', authHeaders()).then(res => {
            $scope.customerOrders = res.data;
        });
    };

    $scope.cancelCustomerOrder = function(orderNumber) {
        if (!confirm('Are you sure you want to cancel order ' + orderNumber + '?')) return;
        $http.post('/api/orders/' + orderNumber + '/cancel', {}, authHeaders()).then(() => {
            showToast('Order cancelled and inventory atomically restocked', 'info');
            $scope.loadCustomerOrders();
        });
    };

    $scope.init();
}]);
