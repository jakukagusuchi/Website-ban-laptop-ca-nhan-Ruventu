import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";

import Header from "../components/Header";
import Footer from "../components/Footer";
import ProductGallery from "../components/ProductGallery";
import ProductInfoSidebar from "../components/ProductInfoSidebar";
import ProductPurchaseRightSidebar from "../components/ProductPurchaseRightSidebar";
import ProductSpecsTabs from "../components/ProductSpecsTabs";
import ProductRecommendations from "../components/ProductRecommendations";

import ComboContents from "../../shared/components/ui/ComboContents";
import LoadingSpinner from "../../shared/components/ui/LoadingSpinner";
import { productService, toProductDetail } from "../../shared/services/productService";

import "./ProductDetail.css";
import { parseSpecifications, resolveProductContent } from './productDetailContent';

export default function ProductDetail() {
  const { id } = useParams();
  return <ProductDetailContent key={id} id={id} />;
}

function mapProduct(data) {
  const mapped = toProductDetail(data);
  mapped.specifications = parseSpecifications(mapped.specifications);
  return mapped;
}

function initialVariantId(product) {
  const variants = product?.variants || [];
  const canBuy = variant => variant.coTheBan !== false &&
    Number(product.loaiSanPham === 'BO_PC' ? variant.soBoCoTheLap : variant.tonCoTheBan) > 0;
  return variants.find(variant => variant.id === product?.defaultVariantId && canBuy(variant))?.id
    ?? variants.find(canBuy)?.id
    ?? product?.defaultVariantId
    ?? null;
}

function ProductDetailContent({ id }) {
  const [product, setProduct] = useState(() => {
    const cached = productService.getCachedProductDetail(id)?.data;
    return cached ? mapProduct(cached) : null;
  });
  const [loading, setLoading] = useState(!product);
  const [error, setError] = useState("");
  const [chosenVariantId, setSelectedVariantId] = useState(null);

  useEffect(() => {
    let active = true;

    async function load(background = false) {
      try {
        const response = await productService.getProductDetail(id, { force: true });
        const data = response?.data;

        if (!data) {
          throw new Error("Không tìm thấy sản phẩm.");
        }

        const mapped = mapProduct(data);

        if (!active) return;

        setError("");
        setProduct(mapped);
      } catch (reason) {
        if (active && !background) {
          setError(
            reason.response?.data?.message ||
              reason.message ||
              "Không tải được sản phẩm.",
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    load();
    const refresh = () => load(true);
    window.addEventListener('focus', refresh);

    return () => {
      active = false;
      window.removeEventListener('focus', refresh);
    };
  }, [id]);

  const selectedVariantId = product?.variants.some(variant => variant.id === chosenVariantId)
    ? chosenVariantId : initialVariantId(product);

  const displayProduct = product ? {
    ...product,
    ...resolveProductContent(product.specifications,product.description,product.category,selectedVariantId),
  } : null;

  const hasInfoSidebar = product && (product.loaiSanPham === "BO_PC" || product.variants.length > 1);

  return (
    <div className="product-detail-page">
      <Header />

      {loading ? (
        <LoadingSpinner text="Đang tải thông tin sản phẩm..." fullPage />
      ) : !product ? (
        <div
          className="product-detail-status product-detail-status--error"
          role="alert"
        >
          {error || "Không tìm thấy sản phẩm."}
        </div>
      ) : (
        <>
          <div className="breadcrumb-container">
            <div className="breadcrumb">
              <Link to="/">Trang chủ</Link>
              <span className="separator">&gt;</span>
              <span>{product.category}</span>
              <span className="separator">&gt;</span>
              <span className="current">{product.name}</span>
            </div>
          </div>

          <div className={"product-main-container" + (hasInfoSidebar ? "" : " product-main-container--without-sidebar")}>
            {hasInfoSidebar && <div className="info-sidebar-column">
              {product.loaiSanPham === "BO_PC" ? (
                <ComboContents items={product.thanhPhan} scrollable />
              ) : (
                <ProductInfoSidebar
                  product={displayProduct}
                  selectedVariantId={selectedVariantId}
                  setSelectedVariantId={setSelectedVariantId}
                />
              )}
            </div>}

            <div className="gallery-column">
              <ProductGallery
                images={product.images}
                discountPercent={product.discountPercent}
                isFullBuild={product.loaiSanPham === "BO_PC"}
              />
            </div>

            <div className="purchase-right-sidebar-column">
              <ProductPurchaseRightSidebar
                product={displayProduct}
                selectedVariantId={selectedVariantId}
              />
            </div>

            <div className="product-description-column">
              <ProductSpecsTabs product={displayProduct} />
            </div>
          </div>
          <ProductRecommendations key={product.id} product={product} />
        </>
      )}

      <Footer />
    </div>
  );
}
