import { useEffect, useMemo, useState } from "react";

import "./HomeScrollbar.css";

import Header from "../components/Header";
import HeroBanner from "../components/HeroBanner";
import InfoBar from "../components/InfoBar";
import CategoryBar from "../components/CategoryBar";
import ProductSection from "../components/ProductSection";
import ConsultationBanner from "../components/ConsultationBanner";
import Footer from "../components/Footer";

import { productService, toProductCard } from "../../shared/services/productService";
import { useCatalogRevision } from "../../shared/services/catalogChanges";
import { categoryTreeIds, isLaptopProduct, laptopCategoryIds, laptopLines } from "./catalogModel";
import useCatalogOptions from '../hooks/useCatalogOptions';

export default function Home() {
  useEffect(() => {
    const root = document.documentElement;
    let timer;
    let nearEdge = false;
    let dragging = false;
    root.classList.add('home-scrollbar');

    function showScrollbar() {
      root.classList.add('home-scrollbar-visible');
      window.clearTimeout(timer);
      if (!nearEdge && !dragging) {
        timer = window.setTimeout(() => root.classList.remove('home-scrollbar-visible'), 1000);
      }
    }

    function onPointerMove(event) {
      if (event.pointerType !== 'mouse') return;
      const atEdge = event.clientX >= root.clientWidth - 10;
      if (atEdge === nearEdge) return;
      nearEdge = atEdge;
      showScrollbar();
    }

    function onPointerDown(event) {
      if (event.pointerType === 'mouse' && event.clientX >= root.clientWidth) {
        dragging = true;
        showScrollbar();
      }
    }

    function releasePointer() {
      dragging = false;
      nearEdge = false;
      showScrollbar();
    }

    window.addEventListener('scroll', showScrollbar, { passive: true });
    window.addEventListener('pointermove', onPointerMove);
    window.addEventListener('pointerdown', onPointerDown);
    window.addEventListener('pointerup', releasePointer);
    window.addEventListener('blur', releasePointer);
    return () => {
      window.clearTimeout(timer);
      root.classList.remove('home-scrollbar', 'home-scrollbar-visible');
      window.removeEventListener('scroll', showScrollbar);
      window.removeEventListener('pointermove', onPointerMove);
      window.removeEventListener('pointerdown', onPointerDown);
      window.removeEventListener('pointerup', releasePointer);
      window.removeEventListener('blur', releasePointer);
    };
  }, []);

  const catalogRevision = useCatalogRevision();
  const catalogOptions = useCatalogOptions();
  const [laptopSpecs, setLaptopSpecs] = useState({});
  const [{ products, loading, error }, setCatalog] = useState(() => {
    const cached = productService.getCachedAllProducts();
    return { products: cached || [], loading: !cached, error: '' };
  });

  useEffect(() => {
    let active = true;

    async function loadProducts() {
      try {
        const items = await productService.getAllProducts({ sort: "moi_nhat" });

        if (active) {
          setCatalog({ products: items, loading: false, error: '' });
        }
      } catch (reason) {
        if (active) {
          setCatalog({ products: [], loading: false, error: reason.response?.data?.message ||
              reason.message ||
              "Không tải được danh sách sản phẩm." });
        }
      }
    }

    loadProducts();

    return () => {
      active = false;
    };
  }, [catalogRevision]);

  const laptops = useMemo(() => {
    const ids = laptopCategoryIds(catalogOptions.categories);
    return products.filter(product => isLaptopProduct(product, ids));
  }, [products, catalogOptions.categories]);
  const laptopProducts = useMemo(() => laptops.slice(0, 4), [laptops]);

  const lineProducts = useMemo(() => laptopLines.map(line => {
    const category = catalogOptions.categories.find(item => item.duongDanUrl === line.slug);
    const ids = category ? categoryTreeIds(catalogOptions.categories, category.id) : new Set();
    return { ...line, products: laptops.filter(product => ids.has(Number(product.categoryId))) };
  }), [laptops, catalogOptions.categories]);
  const laptopBrandIds = useMemo(() => new Set(laptops.map(product => Number(product.brandId))), [laptops]);

  useEffect(() => {
    const missing = laptopProducts.filter(product => !product.specs?.length);
    if (!missing.length) return;

    let active = true;
    Promise.allSettled(missing.map(async product => {
      const { data } = await productService.getProductDetail(product.id);
      const { specs } = toProductCard({ ...data, phienBanMacDinhId: product.defaultVariantId });
      return [product.id, { variantId: product.defaultVariantId, specs }];
    })).then(results => {
      if (active) {
        setLaptopSpecs(Object.fromEntries(results
          .filter(result => result.status === "fulfilled")
          .map(result => result.value)));
      }
    });
    return () => { active = false; };
  }, [laptopProducts]);

  return (
    <div className="home-page">
      <Header />
      <HeroBanner featured={laptops.filter(product => !product.outOfStock).slice(0, 2)} />
      <InfoBar />
      <CategoryBar brandIds={laptopBrandIds} />

      {loading && (
        <div className="container home-catalog-status" role="status">
          Đang tải sản phẩm...
        </div>
      )}

      {error && (
        <div
          className="container home-catalog-status home-catalog-status--error"
          role="alert"
        >
          {error}
        </div>
      )}

      {!loading && !error && (
        <>
          <ProductSection
            id="laptop"
            title="LAPTOP"
            subtitle="Gaming, học tập & làm việc — chọn cấu hình phù hợp với bạn"
            linkText="XEM TẤT CẢ"
            linkUrl="/category/laptop"
            products={laptopProducts.map(product => {
              const fallback = laptopSpecs[product.id];
              return !product.specs?.length && fallback && fallback.variantId === product.defaultVariantId
                ? { ...product, specs: fallback.specs }
                : product;
            })}
          />

          <ConsultationBanner />
          {lineProducts.map(({ slug, title, subtitle, products: items }) => (
            <ProductSection
              key={slug}
              id={slug}
              title={title}
              subtitle={subtitle}
              linkText="XEM TẤT CẢ"
              linkUrl={`/category/${slug}`}
              products={items}
            />
          ))}
        </>
      )}

      <Footer />
    </div>
  );
}
