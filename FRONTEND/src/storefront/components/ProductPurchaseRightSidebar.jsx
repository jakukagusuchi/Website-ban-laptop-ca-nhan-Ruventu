import React, { useState, useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { ShoppingCart, ShieldCheck, Truck, Tag, ChevronRight } from 'lucide-react';
import { cartService } from '../../shared/services/cartService';
import { formatProductPrice } from '../../shared/services/productService';
import './ProductPurchaseRightSidebar.css';
import ProductHighlights from './ProductHighlights';
import StockInterestActions from './StockInterestActions';
import { cartCapacity } from './cartCapacity';

const ProductPurchaseRightSidebar = ({ product, selectedVariantId }) => {
  const [requestedQuantity, setQuantity] = useState(1);
  const adding = useRef(false);
  const [pending, setPending] = useState(false);
  const [purchaseError, setPurchaseError] = useState(null);
  const [cartItems, setCartItems] = useState([]);
  const navigate = useNavigate();

  useEffect(() => {
    let active = true;
    let request = 0;
    setQuantity(1);
    setPurchaseError(null);

    const fetchCart = async () => {
      const currentRequest = ++request;
      try {
        const res = await cartService.getCurrentCart({ force: true });
        const items = res?.data?.data?.items || [];
        if (active && currentRequest === request) setCartItems(items);
      } catch {
        // The cart endpoint still validates the quantity when the customer submits.
      }
    };
    if (selectedVariantId != null) fetchCart();
    window.addEventListener('focus', fetchCart);
    window.addEventListener('cartUpdated', fetchCart);
    return () => {
      active = false;
      window.removeEventListener('focus', fetchCart);
      window.removeEventListener('cartUpdated', fetchCart);
    };
  }, [selectedVariantId]);

  if (!product) return null;

  const activeVariant = product.variants?.find((v) => String(v.id) === String(selectedVariantId)) || null;
  const currentPrice = activeVariant
    ? (activeVariant.giaBanLe ?? activeVariant.currentPrice ?? 0)
    : product.currentPrice;
  const originalPrice = activeVariant
    ? (activeVariant.originalPrice ?? currentPrice)
    : (product.originalPrice ?? currentPrice);
  const discountAmount = originalPrice > currentPrice ? originalPrice - currentPrice : 0;
  const isCombo = product.loaiSanPham === 'BO_PC';

  const rawStock = isCombo
    ? activeVariant?.soBoCoTheLap
    : (activeVariant?.tonCoTheBan ?? activeVariant?.stock);

  const stockKnown =
    rawStock !== null && rawStock !== undefined && Number.isFinite(Number(rawStock));

  const stock = stockKnown ? Math.max(0, Math.floor(Number(rawStock))) : 0;

  const isOutOfStock = Boolean(activeVariant) && stockKnown && stock === 0;

  const canSell =
    Boolean(activeVariant) &&
    stockKnown &&
    stock > 0 &&
    (isCombo ? activeVariant?.coTheBan === true : activeVariant?.coTheBan !== false);

  const stockStatusText = !stockKnown
    ? 'CHƯA SẴN SÀNG'
    : stock <= 0
      ? 'HẾT HÀNG'
      : !canSell
        ? 'TẠM NGỪNG BÁN'
        : `CÒN HÀNG — ${stock} ${isCombo ? 'BỘ' : 'SẢN PHẨM'}`;
  const sku = product.maSanPham || product.id;
  const displayTitle = product.name;

  const capacity = cartCapacity(cartItems, selectedVariantId, stock);
  const quantityInCart = capacity.quantity;
  const availableStock = canSell ? capacity.remaining : 0;
  const checkoutExisting = canSell && !availableStock && Boolean(capacity.checkoutId);

  const quantity = Math.min(requestedQuantity, availableStock);
  const increaseQuantity = () => setQuantity(Math.min(quantity + 1, availableStock));
  const decreaseQuantity = () => setQuantity(Math.max(quantity - 1, 1));

  const submitPurchase = async (buyNow) => {
    if (adding.current || !activeVariant || (!checkoutExisting && quantity <= 0)) return;
    adding.current = true;
    setPending(true);
    setPurchaseError(null);

    try {
      const cart = await cartService.getCurrentCart({ force: true });
      const items = cart.data.data.items;
      setCartItems(items);
      const current = cartCapacity(items, activeVariant.id, stock);
      if (buyNow && checkoutExisting && current.checkoutId && current.quantity === quantityInCart) {
        navigate('/checkout', { state: { cartItemIds: [current.checkoutId] } });
        return;
      }
      if (quantity <= 0 || quantity > current.remaining) {
        throw new Error('Giỏ hàng đã thay đổi. Vui lòng kiểm tra lại số lượng.');
      }
      const response = await cartService.addItem(activeVariant.id, quantity);
      window.dispatchEvent(new CustomEvent('cartUpdated', { detail: { quantity } }));
      if (buyNow) {
        const item = response.data?.data;
        const cartItemId = item?.cartItemId ?? item?.id;
        if (cartItemId) navigate('/checkout', { state: { cartItemIds: [cartItemId] } });
        else navigate('/cart');
      }
    } catch (error) {
      setPurchaseError({ variantId: activeVariant.id, message: error.response?.data?.message ||
        error.message || 'Không thể thêm sản phẩm vào giỏ. Vui lòng thử lại.' });
      window.dispatchEvent(new Event('cartUpdated'));
    } finally {
      adding.current = false;
      setPending(false);
    }
  };

  // Map icons from strings
  const renderIcon = (iconName) => {
    switch (iconName) {
      case 'shield':
        return <ShieldCheck size={24} className="policy-icon" />;
      case 'truck':
        return <Truck size={24} className="policy-icon" />;
      case 'tag':
        return <Tag size={24} className="policy-icon" />;
      default:
        return <ShieldCheck size={24} className="policy-icon" />;
    }
  };

  const tags =
    product.tags && product.tags.length > 0
      ? product.tags
      : [product.category?.toUpperCase(), product.brand?.toUpperCase()].filter(Boolean);

  return (
    <div className="purchase-right-sidebar-container">
      <div className="tags-wrapper">
        {tags.map((tag, index) => (
          <span key={index} className={index === 0 ? 'tag-red' : 'tag-outline'}>
            {tag}
          </span>
        ))}
      </div>

      <h1 className="product-title" title={displayTitle}>
        {displayTitle}
      </h1>

      {product.variants?.length > 1 && activeVariant && (
        <p className="selected-variant-name" title={activeVariant.tenPhienBan}>
          Phiên bản: {activeVariant.tenPhienBan}
        </p>
      )}

      <div className="sku-container">
        <span className="sku-label">MÃ SẢN PHẨM:</span>
        <span className="sku-value">{sku}</span>
      </div>

      <div className="price-container">
        {originalPrice > currentPrice && (
          <div className="price-top-row">
            <span className="original-price">{formatProductPrice(originalPrice)}</span>
            <div className="save-badge">TIẾT KIỆM {formatProductPrice(discountAmount)}</div>
          </div>
        )}
        <div className="price-bottom-row">
          <span className="current-price">{formatProductPrice(currentPrice)}</span>
          <span className="vat-note">Đã bao gồm VAT</span>
        </div>
      </div>

      <div className="stock-status-box">
        <div className={`stock-dot${canSell ? '' : ' stock-dot--muted'}`} />

        {stockStatusText}

        {quantityInCart > 0 && <span className="stock-in-cart">(Trong giỏ: {quantityInCart})</span>}
      </div>

      {!canSell && activeVariant?.lyDoChuaTheBan && (
        <p className="purchase-stock-message">{activeVariant.lyDoChuaTheBan}</p>
      )}

      <div className="quantity-section">
        <div className="qty-label">SỐ LƯỢNG</div>
        <div className="qty-controls">
          <button
            className="qty-btn"
            onClick={decreaseQuantity}
            disabled={availableStock <= 0 || quantity <= 1}
          >
            -
          </button>
          <input
            type="text"
            className="qty-input"
            value={checkoutExisting ? quantityInCart : quantity}
            readOnly
            disabled={availableStock <= 0}
          />
          <button
            className="qty-btn"
            onClick={increaseQuantity}
            disabled={availableStock <= 0 || quantity >= availableStock}
          >
            +
          </button>
        </div>
        <div className="total-calc">
          <span className="total-label">TỔNG CỘNG</span>
          <span className="total-price">
            {formatProductPrice(currentPrice * (checkoutExisting ? quantityInCart : quantity))}
          </span>
        </div>
      </div>

      <div className="action-buttons">
        {isOutOfStock ? (
          product.stockNotificationWebsiteEnabled !== false && <StockInterestActions
            key={activeVariant.id}
            variantId={activeVariant.id}
            productName={product.name}
            variantName={activeVariant.tenPhienBan}
            outOfStock={isOutOfStock}
          />
        ) : (
          <>
            <button
              type="button"
              className="sidebar-btn-buy-now"
              disabled={pending || (!checkoutExisting && availableStock <= 0)}
              onClick={() => submitPurchase(true)}
            >
              <ChevronRight size={20} className="btn-icon" />

              {checkoutExisting ? 'MUA NGAY TỪ GIỎ' : !canSell ? stockStatusText : availableStock <= 0 ? 'ĐÃ ĐẠT GIỚI HẠN' : 'MUA NGAY'}
            </button>

            <button
              type="button"
              className="sidebar-btn-add-cart"
              disabled={pending || availableStock <= 0}
              onClick={() => submitPurchase(false)}
            >
              <ShoppingCart size={20} className="btn-icon" />

              {!canSell
                ? stockStatusText
                : availableStock <= 0
                  ? 'ĐÃ ĐẠT GIỚI HẠN'
                  : 'THÊM VÀO GIỎ HÀNG'}
            </button>
          </>
        )}
      </div>

      {purchaseError?.variantId === activeVariant?.id && purchaseError && <p role="alert">{purchaseError.message}</p>}

      <div className="policy-grid">
        {product.policies.map((policy, index) => (
          <div key={index} className="policy-item">
            {renderIcon(policy.icon)}
            <div className="policy-text">
              <strong>{policy.title}</strong>
              <span>{policy.desc}</span>
            </div>
          </div>
        ))}
      </div>

      <ProductHighlights product={product} selectedVariantId={selectedVariantId} />
    </div>
  );
};

export default ProductPurchaseRightSidebar;
